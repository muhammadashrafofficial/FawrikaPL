-dontobfuscate

# 1. حماية WorkManager و Room الداخلي الخاص به (سبب الكراش الحالي)
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.startup.Initializer { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}

# 2. حماية موديلات البيانات واستجابات الشبكة وكلاسات الكاش
-keep class com.example.fawrikapl.core.model.** { *; }
-keep class com.example.fawrikapl.core.network.** { *; }
-keep class com.example.fawrikapl.core.database.** { *; }
-keep class com.example.fawrikapl.MainActivityKt** { *; }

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

# 4. تجاهل تحذيرات المكتبات أثناء البناء
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**