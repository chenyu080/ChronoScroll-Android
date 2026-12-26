# ChronoScroll R8 / ProGuard rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations

# Domain models, enums & Room entities
-keep class com.chronoscroll.app.domain.model.** { *; }
-keep class com.chronoscroll.app.data.entity.** { *; }

# JSON Backup DTOs & kotlinx.serialization serializers (R8 full-mode safe)
-keep class com.chronoscroll.app.data.backup.** { *; }
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.chronoscroll.app.**$$serializer { *; }
-keepclassmembers class com.chronoscroll.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.chronoscroll.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Jetpack Glance ActionCallback reflection instantiation
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# WorkManager CoroutineWorker / ListenableWorker reflection instantiation
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
