# ProGuard rules for AuraGallery release builds.

# --- Kotlin / Coroutines ---
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# --- Hilt ---
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel { *; }
-dontwarn dagger.hilt.**

# --- Room ---
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# --- WorkManager ---
-keep class androidx.work.** { *; }
-dontwarn androidx.work.**

# --- TensorFlow Lite ---
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**
-keep class org.tensorflow.lite.support.** { *; }

# --- Compose ---
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# --- Kotlinx Serialization ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.auragallery.app.**$$serializer { *; }
-keepclassmembers class com.auragallery.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.auragallery.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Keep app data classes (used by Room + serialization) ---
-keep class com.auragallery.app.data.local.entity.** { *; }
-keep class com.auragallery.app.domain.model.** { *; }

# --- Coil / Telephoto ---
-dontwarn coil.**
-dontwarn me.saket.telephoto.**
