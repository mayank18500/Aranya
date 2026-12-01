# Aranya Offline On-Device LLM Guide

This document summarizes the key architectural decisions, setup steps, troubleshooting fixes, and operational constraints for running an offline LLM inside the **Aranya** Android app.

---

## 1. Why LiteRT-LM Instead of Ollama?

| Option | How It Works | Offline on Phone? | Notes |
| :--- | :--- | :--- | :--- |
| **Ollama (Desktop/Server)** | Go daemon wrapping `llama.cpp` | ❌ No (requires PC on Wi-Fi) | Useful for local testing via `http://<pc-ip>:11434/api/chat`, not standalone on Android. |
| **Google LiteRT-LM** *(Chosen)* | Native Android AAR (`com.google.ai.edge.litertlm`) | ✅ Yes | Kotlin API, Coroutine/Flow streaming, optional OpenCL GPU support, no C++ NDK build setup required. |
| **llama.cpp (NDK / JNI)** | Custom C++ NDK build | ✅ Yes | Supports raw `.gguf` files directly, but requires managing native CMake/JNI wrappers. |

---

## 2. Project Integration Summary

### Dependencies & Build Configuration
- **`gradle/libs.versions.toml`**: Kotlin updated to `2.4.21` to match LiteRT-LM's Kotlin metadata version.
- **`app/build.gradle.kts`**: Added `com.google.ai.edge.litertlm:litertlm-android:0.19.1`.
- **`app/src/main/AndroidManifest.xml`**: Added OpenCL native library declarations inside `<application>` for optional GPU delegation:
  ```xml
  <uses-native-library android:name="libvndksupport.so" android:required="false" />
  <uses-native-library android:name="libOpenCL.so" android:required="false" />
  ```

### Runtime Architecture
- **`LiteRTAssistantRepository`** (`app/src/main/java/com/example/aranya/data/repository/LiteRTAssistantRepository.kt`):
  - Owns a dedicated **single-thread executor** (`Executors.newSingleThreadExecutor()`) and a `Mutex` so model initialization, streaming, conversation resets, and `close()` never block the main UI thread or race each other.
  - Scans `context.filesDir` (e.g., `model.litertlm`, `Qwen3-0.6B.litertlm`, `gemma-4-E2B-it.litertlm`) and `context.getExternalFilesDir(null)` for `.litertlm` weights.
  - Falls back gracefully to an informative regional notice if no model file is present on the device.
- **`MainActivity`** (`app/src/main/java/com/example/aranya/MainActivity.kt`):
  - Lazily initializes `LiteRTAssistantRepository(applicationContext)` and releases native engine/conversation handles in `onDestroy()`.

---

## 3. Model Selection & Device Deployment

### Tested Model
- **Model**: `Qwen3-0.6B.litertlm` (~585 MB, e.g. from `gbpeck/Qwen3-0.6B-litertlm-jinja` or `litert-community/Qwen3-0.6B` on Hugging Face).
- **Important Rule**: Never bundle `.litertlm` files inside `app/src/main/assets/` or the APK. Keep weights in app storage (`filesDir`) via `adb` for local testing or an in-app download / Play AI Delivery for production.

### Pushing a Model via `adb`
```bash
# 1. Push model to device temporary storage
adb push /path/to/Qwen3-0.6B.litertlm /data/local/tmp/model.litertlm

# 2. Copy into Aranya's private internal storage
adb shell run-as com.example.aranya cp /data/local/tmp/model.litertlm files/

# 3. Clean up temporary file
adb shell rm /data/local/tmp/model.litertlm

# 4. Restart the app
adb shell am force-stop com.example.aranya && adb shell am start -n com.example.aranya/.MainActivity
```

---

## 4. Key Issues Solved & Performance Optimizations

### Issue 1: Jinja Chat Template Failure
- **Symptom**: `Failed to start nativeSendMessageAsync Internal: Failed to apply template : invalid operation : tried to use + operator on unsupported types string and sequence`
- **Cause**: Some `.litertlm` exports embed complex server-oriented Jinja templates (for tool calling/reasoning) that use `+` operations unsupported by the mobile C++ template engine (`minijinja`).
- **Fix**: Pass an explicit ChatML template via `ConversationConfig(chatTemplate = ...)` in `LiteRTAssistantRepository`:
  ```jinja2
  {%- for message in messages %}
  <|im_start|>{{ message.role }}
  {{ message.content }}<|im_end|>
  {%- endfor %}
  {%- if add_generation_prompt %}
  <|im_start|>assistant
  {%- endif %}
  ```

### Issue 2: Slow Token Generation & UI Lag
- **Cause 1 (Single-Thread CPU Fallback)**: When `Backend.GPU()` fails to modify the graph with the OpenCL delegate on a device, falling back to `Backend.CPU()` with default `threadCount = null` can underutilize multi-core mobile CPUs.
  - **Fix**: Explicitly configure multi-threading on CPU fallback:
    ```kotlin
    val cores = Runtime.getRuntime().availableProcessors()
    val cpuThreads = (cores - 2).coerceAtLeast(4)
    Backend.CPU(threadCount = cpuThreads)
    ```
- **Cause 2 (Compose Recomposition Thrashing)**: Updating `StateFlow` on every individual token forced excessive Compose UI redraws.
  - **Fix**: Batch streaming UI updates to at most once every **50 ms** during `stream.collect`, followed by a final update when generation completes.

---

## 5. Offline Token Limits & Memory Constraints

Even offline, an LLM still has practical limits—not from billing or API rate limits, but from **model architecture** and **device hardware**:

| Constraint | Cloud API | Offline Mobile (LiteRT-LM) |
| :--- | :--- | :--- |
| **Usage / Rate Limits** | Pay-per-token & RPM quotas | **None** (free, unlimited, private) |
| **Context Window** | 128K–1M+ tokens | Typically **2,048–4,096 tokens** (bounded by model RoPE & RAM) |
| **KV Cache & RAM** | Server-side GPU VRAM | Phone RAM; oversized `maxNumTokens` risks Android **OOM** kills |
| **Prefill Latency** | Fast cluster prefill | Grows noticeably on mobile CPU as chat history accumulates |

### Practical Controls in LiteRT-LM
- `EngineConfig(maxNumTokens = ...)`: Caps total context window memory allocated in RAM.
- `ConversationConfig(maxOutputToken = ...)`: Caps maximum tokens generated for a single response.
- **Best Practice**: Keep active conversation history concise or use `clearChat()` (which closes and recreates the `Conversation` while keeping the `Engine` loaded) to maintain fast response times.
