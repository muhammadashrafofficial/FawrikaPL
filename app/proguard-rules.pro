-dontobfuscate

# 1. حماية WorkManager و Room الداخلي الخاص به (سبب الكراش الحالي)
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.startup.Initializer { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}

# الحفاظ على المعلومات اللازمة لمكتبة Gson لقراءة القوائم والـ TypeToken
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# حماية جميع كلاسات الموديل من تغيير أسماء المتغيرات
-keep class com.example.fawrikapl.core.model.** { *; }

# حماية كلاس الكاش المحلي في FplRepository
-keep class com.example.fawrikapl.core.data.SlimBootstrapCache { *; }
-keepclassmembers class com.example.fawrikapl.core.model.** { <fields>; }
-keep class com.example.fawrikapl.core.data.SlimBootstrapCache { *; }
-keepattributes Signature, *Annotation*
# 2. حماية موديلات البيانات واستجابات الشبكة وكلاسات الكاش
-keep class com.example.fawrikapl.core.model.** { *; }
-keep class com.example.fawrikapl.core.network.** { *; }
-keep class com.example.fawrikapl.core.data.** { *; }
-keep class com.example.fawrikapl.MainActivityKt** { *; }

-keep class com.example.fawrikapl.core.model.** { *; }
-keepattributes Signature, *Annotation*

# 3. حماية Retrofit و Gson
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking interface * {
    @retrofit2.http.* <methods>;
}
-keep,allowshrinking class kotlin.coroutines.Continuation
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep public class * implements java.lang.reflect.Type
-keepattributes Signature, *Annotation*
# 4. تجاهل تحذيرات المكتبات أثناء البناء
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# ---------- Gson / Retrofit ----------
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod

# كل الـ DTOs اللي بتتحول من/إلى JSON
-keep class com.example.fawrikapl.core.model.** { *; }

# كلاس الكاش الخاص في FplRepository (Gson بيقراه ويكتبه)
-keep class com.example.fawrikapl.core.data.SlimBootstrapCache { *; }

# واجهة Retrofit
-keep interface com.example.fawrikapl.core.network.FplApi { *; }

# Remove all debug/verbose/info logs in Release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# Fawrika team-analysis Retrofit/Gson reflection models only.
# Append to app/proguard-rules.pro. Keep existing rules unchanged.
# -dontobfuscate alone does not prevent shrinking or optimization.
-keep class com.example.fawrikapl.features.home.analysis.AnalysisPlayer { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisEventRaw { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisTeam { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisBootstrap { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisHistoryRaw { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisHistoryResponse { *; }
-keep class com.example.fawrikapl.features.home.analysis.AnalysisFixtureRaw { *; }
-keep interface com.example.fawrikapl.features.home.analysis.AnalysisApi { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
