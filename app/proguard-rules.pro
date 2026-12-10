# Keep Gson/Retrofit DTOs: they are populated reflectively by Gson and R8
# must not rename their fields, even when every field has @SerializedName.
-keep class com.romio.remotecontrol.data.remote.** { *; }
-keep class com.romio.remotecontrol.data.local.** { *; }
-keep class com.romio.remotecontrol.data.model.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepattributes EnclosingMethod
# Native JNI bridge: class and method names are resolved at runtime by the
# C++ library (libromio_native.so), so R8 must not rename them.
-keep class com.romio.remotecontrol.security.NativeSecrets { *; }
-keep class com.romio.remotecontrol.security.ShaikhCheck { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn com.google.gson.**
