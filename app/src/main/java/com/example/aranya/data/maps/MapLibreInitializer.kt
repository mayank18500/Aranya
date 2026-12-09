package com.example.aranya.data.maps

import android.content.Context
import android.os.Handler
import android.os.Looper
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.offline.OfflineManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object MapLibreInitializer {

    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        val appContext = context.applicationContext
        val initBlock = {
            if (!initialized) {
                MapLibre.getInstance(appContext)

                val dispatcher = Dispatcher().apply {
                    maxRequests = MapProviderConstants.OPENFREEMAP_MAX_TOTAL_REQUESTS
                    maxRequestsPerHost = MapProviderConstants.OPENFREEMAP_MAX_PARALLEL_REQUESTS
                }
                val client = OkHttpClient.Builder()
                    .dispatcher(dispatcher)
                    .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
                    .retryOnConnectionFailure(true)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(25, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .callTimeout(35, TimeUnit.SECONDS)
                    .addInterceptor { chain ->
                        val req = chain.request().newBuilder()
                            .header("User-Agent", MapProviderConstants.USER_AGENT)
                            .build()
                        chain.proceed(req)
                    }
                    .build()

                HttpRequestUtil.setOkHttpClient(client)
                OfflineManager.getInstance(appContext)
                    .setOfflineMapboxTileCountLimit(250_000L)
                initialized = true
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            initBlock()
        } else {
            val latch = CountDownLatch(1)
            Handler(Looper.getMainLooper()).post {
                try {
                    initBlock()
                } finally {
                    latch.countDown()
                }
            }
            runCatching { latch.await(5L, TimeUnit.SECONDS) }
        }
    }
}
