# Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keep @kotlinx.serialization.Serializable class com.shenqi.weather.** { *; }

# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**

# Glance
-keep class androidx.glance.** { *; }

# DataStore
-keep class androidx.datastore.** { *; }

# Koin
-keep class org.koin.** { *; }
-keep class com.shenqi.weather.di.** { *; }
-keep class com.shenqi.weather.worker.** { *; }
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }

# WorkManager + Room (WorkManager 内部使用 Room，R8 会 strip 构造函数)
-keep class com.shenqi.weather.ShenqiApplication { *; }
-keepclassmembers class * extends android.app.Application {
    <init>();
}
-keep class androidx.work.** { *; }
-keep class androidx.work.impl.** { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class *
-dontwarn androidx.room.**
