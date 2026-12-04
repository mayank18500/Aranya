# Aranya multimodal assistant

## Model setup

Aranya keeps the existing Qwen 0.6B text model for regular chat and document questions. Image questions require a separate multimodal `.litertlm` model; the app does not infer image contents with Qwen.

The first supported model candidate is `gemma-4-E2B-it.litertlm`. Use the generic Android LiteRT-LM artifact from the `litert-community/gemma-4-E2B-it-litert-lm` model repository. It is about 2.6 GB. The CMF Phone 2 Pro Mali GPU has not been device-validated yet, so the app tries GPU and then CPU. Keep several GB of free device storage for the extra model and runtime files.

Copy the downloaded model into the app's private files directory for local development:

```text
adb push gemma-4-E2B-it.litertlm /data/local/tmp/gemma-4-E2B-it.litertlm
adb shell run-as com.example.aranya cp /data/local/tmp/gemma-4-E2B-it.litertlm files/
adb shell rm /data/local/tmp/gemma-4-E2B-it.litertlm
```

The app detects Gemma 4 E2B files in its internal files directory or app-specific external files directory. The Qwen model remains installed separately. Production distribution should use a model-delivery mechanism rather than bundling either multi-gigabyte model in the APK.

## Attachments

- Gallery images use Android Photo Picker.
- Camera capture delegates to the installed camera app and writes into app cache through `FileProvider`.
- PDFs and TXT files use the Storage Access Framework. PDF text is extracted locally with PDFBox-Android.
- Documents are limited to 25 MB and 120 PDF pages. Text is chunked and the three chunks with the most query-term matches are passed to Qwen. Scanned PDFs without embedded text currently report that offline OCR is unavailable.
- Images are downsampled to a maximum 1280-pixel side and sent with the question to the vision model. If Gemma is missing or fails to load, the assistant says image understanding is unavailable; it does not fabricate a description.

Switching between Qwen and Gemma releases the current engine before loading the other to reduce peak memory. The visible chat remains, and recent text turns are included in the next model prompt after a switch; image pixels themselves are not retained as cross-model context.
