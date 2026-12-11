-dontobfuscate

# 1. WorkManager & Startup
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.startup.Initializer { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}

# 2. Gson & Retrofit Core Attributes
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep public class * implements java.lang.reflect.Type
-keep,allowshrinking class kotlin.coroutines.Continuation
-keepclassmembers,allowshrinking interface * {
    @retrofit2.http.* <methods>;
}

# 3. App Models & Local Cache (Gson only needs fields)
-keep class com.example.fawrikapl.core.model.** {
    <fields>;
}
-keep class com.example.fawrikapl.core.data.SlimBootstrapCache {
    <fields>;
}

# 4. Analysis Feature Models
-keep class com.example.fawrikapl.features.home.analysis.AnalysisPlayer { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisEventRaw { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisTeam { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisBootstrap { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisHistoryRaw { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisHistoryResponse { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisFixtureRaw { *; }
-keep interface com.example.fawrikapl.features.home.analysis.AnalysisApi { *; }

# 5. Strip Log calls in Release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# 6. Ignore Third-Party Warnings
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**