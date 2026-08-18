Place the following TFLite model files in this directory:
  - clip_image_encoder.tflite  (224x224 RGB -> 512-dim Float32 image embedding)
  - clip_text_encoder.tflite   (77-token int32 -> 512-dim Float32 text embedding)

When these files are absent, AuraGallery falls back to a deterministic
hash-based pseudo-embedding so the entire pipeline (Room, vector search, UI)
remains end-to-end testable. This is what powers the debug build.

For production, download a quantised mobile CLIP model from
  https://www.tensorflow.org/lite/models/convert_metadata
or convert your own with `convert_to_tflite.py` (see /scripts).

DO NOT commit the .tflite files to Git (they are gitignored by default).
