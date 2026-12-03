# ==============================================================================
# ProGuard / R8 Rules for AppleClock (Release Full Mode + Shrink Resources)
# ==============================================================================

# Preserve line numbers and source file names for readable crash stack traces (with mapping.txt)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Kotlin annotations & metadata needed by serialization / Compose
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod

# ------------------------------------------------------------------------------
# kotlinx.serialization (app data models + HyperIsland-ToolKit models)
# Note: hyperisland_kit-0.4.5 ships an empty consumer proguard.txt, so explicit
# keep rules here are required to prevent R8 from breaking Hyper Island JSON.
# ------------------------------------------------------------------------------
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.appleclock.android.data.model.**$$serializer { *; }
-keepclassmembers class com.appleclock.android.data.model.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.appleclock.android.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.appleclock.android.data.model.** { *; }

-keep,includedescriptorclasses class io.github.d4viddf.hyperisland_kit.models.**$$serializer { *; }
-keepclassmembers class io.github.d4viddf.hyperisland_kit.models.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class io.github.d4viddf.hyperisland_kit.models.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class io.github.d4viddf.hyperisland_kit.models.** { *; }
-keep class io.github.d4viddf.hyperisland_kit.models.** { *; }

# Keep Android components declared in AndroidManifest.xml
-keep public class com.appleclock.android.ClockApplication
-keep public class com.appleclock.android.MainActivity
-keep public class com.appleclock.android.ui.ringing.AlarmRingingActivity
-keep public class com.appleclock.android.receiver.** { *; }
-keep public class com.appleclock.android.service.** { *; }

# Strip verbose / debug / info logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
