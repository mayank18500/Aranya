package com.example.aranya.data.sos

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SmsMessage
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class SosStatus(val label: String) {
    QUEUED("Queued"), SENDING("Sending"), SENT("Sent"), DELIVERED("Delivered"),
    FAILED("Failed"), UNKNOWN("Send status unknown"), CANCELED("Canceled")
}

data class SosRecipientResult(
    val id: String,
    val number: String,
    val status: SosStatus,
    val detail: String
)

class SosOutbox(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("sos", Context.MODE_PRIVATE)
    private val _results = MutableStateFlow(readResults())
    val results = _results.asStateFlow()
    private val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == OUTBOX) _results.value = readResults()
    }

    fun observe() {
        prefs.registerOnSharedPreferenceChangeListener(listener)
        _results.value = readResults()
        resume()
    }

    fun close() = prefs.unregisterOnSharedPreferenceChangeListener(listener)

    fun recipients(): List<String> {
        val saved = JSONArray(prefs.getString("recipients", "[]"))
        return List(saved.length()) { saved.getString(it) }
    }

    fun saveRecipients(numbers: List<String>): Boolean =
        prefs.edit().putString("recipients", JSONArray(numbers).toString()).commit()

    fun isSmsDevice(): Boolean = app.packageManager.hasSystemFeature(
        if (Build.VERSION.SDK_INT >= 33) PackageManager.FEATURE_TELEPHONY_MESSAGING
        else PackageManager.FEATURE_TELEPHONY
    )

    fun canSendDirectly(): Boolean =
        isSmsDevice() &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    fun enqueue(message: String, recipients: List<String>): Boolean {
        if (recipients.isEmpty() || !canSendDirectly()) return false
        val ids = synchronized(lock) {
            val entries = read()
            // Keep one active alert so repeated taps cannot send the same distress call twice.
            if (entries.any { it.isPending() }) return false
            val now = System.currentTimeMillis()
            val newEntries = recipients.distinct().map { number ->
                JSONObject()
                    .put("id", UUID.randomUUID().toString())
                    .put("number", number)
                    .put("message", message)
                    .put("created", now)
                    .put("status", SosStatus.QUEUED.name)
            }
            if (!write(newEntries + entries.take(30))) return false
            newEntries.map { it.getString("id") }
        }
        ids.forEach(::schedule)
        immediateSender.execute { ids.forEach { sendOrWait(it) } }
        return true
    }

    fun resume() {
        read().filter { it.isPending() }.forEach { schedule(it.getString("id")) }
    }

    fun cancelQueued() {
        synchronized(lock) {
            val entries = read()
            entries.filter { it.status() == SosStatus.QUEUED }
                .forEach { it.setStatus(SosStatus.CANCELED) }
            write(entries)
        }
    }

    private fun schedule(id: String) {
        val work = OneTimeWorkRequestBuilder<SosSmsWorker>()
            .setInputData(workDataOf("id" to id))
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                }
            }
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork("sos-$id", ExistingWorkPolicy.KEEP, work)
    }

    internal fun sendOrWait(id: String): Boolean = synchronized(lock) {
        val entries = read()
        val entry = entries.firstOrNull { it.optString("id") == id } ?: return false
        val now = System.currentTimeMillis()
        when (entry.status()) {
            SosStatus.SENDING -> {
                if (now - entry.getLong("started") < CALLBACK_TIMEOUT_MS) return true
                entry.setStatus(SosStatus.UNKNOWN, "Android did not report a send result.")
            }
            SosStatus.QUEUED -> {
                if (now - entry.getLong("created") >= ALERT_LIFETIME_MS) {
                    entry.setStatus(SosStatus.FAILED, "The 24-hour retry window expired.")
                } else if (!canSendDirectly()) {
                    entry.setStatus(SosStatus.FAILED, "Direct SMS is unavailable. Use the SMS app.")
                } else {
                    val subscriptionId = SmsManager.getDefaultSmsSubscriptionId()
                    if (subscriptionId < 0) {
                        entry.setStatus(SosStatus.QUEUED, "Waiting for a default SMS SIM.")
                    } else {
                        val attempt = UUID.randomUUID().toString()
                        entry.put("attempt", attempt).put("started", now).setStatus(SosStatus.SENDING)
                        if (!write(entries)) return true
                        try {
                            val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                app.getSystemService(SmsManager::class.java).createForSubscriptionId(subscriptionId)
                            } else {
                                @Suppress("DEPRECATION")
                                SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                            }
                            manager.sendTextMessage(
                                entry.getString("number"), null, entry.getString("message"),
                                callback(id, attempt, SENT), callback(id, attempt, DELIVERED)
                            )
                            return true
                        } catch (error: RuntimeException) {
                            entry.setStatus(SosStatus.FAILED, "Android could not submit the SMS. Check your SMS settings.")
                        }
                    }
                }
            }
            else -> return false
        }
        !write(entries) || entry.isPending()
    }

    private fun callback(id: String, attempt: String, action: String): PendingIntent {
        val intent = Intent(app, SosSmsReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("aranya-sos://sms/$id/$attempt"))
        val mutability = if (action == DELIVERED) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE
        val oneShot = if (action == SENT) PendingIntent.FLAG_ONE_SHOT else 0
        return PendingIntent.getBroadcast(app, 0, intent, mutability or oneShot)
    }

    internal fun recordCallback(id: String, attempt: String, action: String?, result: Int, deliveryConfirmed: Boolean) {
        synchronized(lock) {
            val entries = read()
            val entry = entries.firstOrNull { it.optString("id") == id && it.optString("attempt") == attempt }
                ?: return
            val status = entry.status()
            if (action == DELIVERED && deliveryConfirmed &&
                status in setOf(SosStatus.SENDING, SosStatus.SENT, SosStatus.UNKNOWN)
            ) {
                entry.setStatus(SosStatus.DELIVERED)
            } else if (action == SENT && status in setOf(SosStatus.SENDING, SosStatus.UNKNOWN)) {
                when (result) {
                    Activity.RESULT_OK -> entry.setStatus(SosStatus.SENT)
                    SmsManager.RESULT_ERROR_NO_SERVICE, SmsManager.RESULT_ERROR_RADIO_OFF,
                    SmsManager.RESULT_RADIO_NOT_AVAILABLE, SmsManager.RESULT_RIL_RADIO_NOT_AVAILABLE,
                    SmsManager.RESULT_RIL_NETWORK_NOT_READY, SmsManager.RESULT_RIL_SMS_SEND_FAIL_RETRY,
                    SmsManager.RESULT_SMS_SEND_RETRY_FAILED ->
                        entry.setStatus(SosStatus.QUEUED, "Waiting for SMS service.")
                    else -> entry.setStatus(SosStatus.FAILED, "Android reported SMS error $result.")
                }
            } else {
                return
            }
            write(entries)
        }
        // A late confirmed transient failure can arrive after the previous job has finished.
        if (read().any { it.optString("id") == id && it.isPending() }) schedule(id)
    }

    private fun readResults() = read().map {
        SosRecipientResult(it.getString("id"), it.getString("number"), it.status(), it.optString("detail"))
    }

    private fun read(): List<JSONObject> {
        val entries = JSONArray(prefs.getString(OUTBOX, "[]"))
        return List(entries.length()) { entries.getJSONObject(it) }
    }

    private fun write(entries: List<JSONObject>): Boolean =
        prefs.edit().putString(OUTBOX, JSONArray(entries).toString()).commit()

    private fun JSONObject.status() = SosStatus.valueOf(getString("status"))

    private fun JSONObject.isPending() = status() in setOf(SosStatus.QUEUED, SosStatus.SENDING)

    private fun JSONObject.setStatus(status: SosStatus, detail: String = "") {
        put("status", status.name).put("detail", detail)
    }

    companion object {
        private const val OUTBOX = "outbox"
        private const val SENT = "com.example.aranya.SOS_SMS_SENT"
        private const val DELIVERED = "com.example.aranya.SOS_SMS_DELIVERED"
        private const val CALLBACK_TIMEOUT_MS = 120_000L
        private const val ALERT_LIFETIME_MS = 86_400_000L
        private val lock = Any()
        private val immediateSender = Executors.newSingleThreadExecutor()
    }
}

class SosSmsWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val id = inputData.getString("id") ?: return Result.failure()
        return if (SosOutbox(applicationContext).sendOrWait(id)) Result.retry() else Result.success()
    }
}

class SosSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val parts = intent.data?.pathSegments ?: return
        if (parts.size != 2) return
        val report = intent.getByteArrayExtra("pdu")
        val format = intent.getStringExtra("format")
        val deliveryConfirmed = resultCode == Activity.RESULT_OK && report != null && format != null &&
            SmsMessage.createFromPdu(report, format)?.status == 0
        SosOutbox(context).recordCallback(parts[0], parts[1], intent.action, resultCode, deliveryConfirmed)
    }
}
