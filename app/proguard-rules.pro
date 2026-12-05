# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# SaveWise Domain & Room Entities
-keep class com.example.savewise.domain.model.** { *; }
-keep class com.example.savewise.data.local.** { *; }
-keepnames class com.example.savewise.data.remote.AiSavingsCoachService*

# Kotlin Serialization & Coroutines
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# Firebase Firestore & AI Logic
-keepclassmembers class com.google.firebase.ai.** { *; }
-keepattributes Exceptions,InnerClasses

