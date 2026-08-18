AuraGallery — TFLite models directory
=====================================

AuraGallery AUTOMATICALLY downloads the CLIP TFLite model files on first run
from the HuggingFace CDN. The user does not need to do anything; the download
happens in the background as soon as the user grants photo permission.

If you want to PRE-BUNDLE the models in the APK instead (for an offline-only
distribution variant), drop these two files in this directory:

  - clip_image_encoder.tflite   (224x224 RGB → 512-dim Float32 image embedding)
  - clip_text_encoder.tflite    (77-token int32 → 512-dim Float32 text embedding)

Both must be int8-quantised mobile CLIP variants (e.g. from
https://huggingface.co/rocca/clip-vit-base-patch32-tflite). When the files
exist in this directory, the ClipEngine will memory-map them directly instead
of going to the network.

DO NOT commit the .tflite files to Git — they are gitignored by default.
