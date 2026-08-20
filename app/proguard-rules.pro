# Keep JavaScript Interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep WebBridge package
-keep class com.temnaarea.app.bridge.** { *; }

# Keep Models for Gson serialization
-keep class com.temnaarea.app.printer.model.** { *; }
-keepclassmembers class com.temnaarea.app.printer.model.** { *; }
-keep class com.temnaarea.app.printer.queue.PrintJob { *; }

# Gson specific rules
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }

# Coroutines rules
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
