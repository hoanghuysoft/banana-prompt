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

# Line numbers for release stack traces
-keepattributes SourceFile,LineNumberTable

# ObjectBox
-keepclassmembers class * {
    @io.objectbox.annotation.Entity <fields>;
}
-keep class io.objectbox.annotation.Entity
-keep class io.objectbox.annotation.Id
-keep class * extends io.objectbox.BoxStore { *; }
-keep class * extends io.objectbox.Cursor { *; }
-keep class com.techfox.bananaprompt.data.db.** { *; }

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class com.techfox.bananaprompt.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.techfox.bananaprompt.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.techfox.bananaprompt.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.techfox.bananaprompt.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Google Auth Library optional logger
-dontwarn org.slf4j.**