# BrewQuest R8 / ProGuard Rules

# Preserve generic signatures, annotations, and inner classes for Retrofit & Gson
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# Keep ViewModel & AndroidViewModel constructors used via reflection by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(...);
}

# Keep all data models (Gson serialization + Parcelable)
-keep class com.brewquest.app.data.model.** { *; }
-keepclassmembers class com.brewquest.app.data.model.** { *; }

# Keep Retrofit service interfaces and method signatures
-keep interface com.brewquest.app.data.remote.BaristaApiService { *; }
-keep,allowobfuscation,allowshrinking interface com.brewquest.app.data.remote.** { *; }
-keepclassmembers interface com.brewquest.app.data.remote.** { *; }
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# Gson rules
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Parcelable CREATOR preservation
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Retrofit2 & OkHttp3 standard rules
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement