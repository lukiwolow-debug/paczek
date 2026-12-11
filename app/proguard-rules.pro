# Keep Room Database entities, DAOs, and generated implementations for R8 release builds
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.** { *; }
-keep class com.example.model.** { *; }

# Keep @Keep classes and Kotlin metadata attributes for R8 release builds
-keep @androidx.annotation.Keep class * { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep Compose ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
