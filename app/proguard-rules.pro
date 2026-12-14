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

# Suppress warnings for missing classes
-dontwarn aQute.bnd.annotation.spi.ServiceConsumer
-dontwarn aQute.bnd.annotation.spi.ServiceProvider
-dontwarn org.slf4j.impl.StaticLoggerBinder

# Keep rules for iText7 and its dependencies
-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**
-dontwarn java.awt.**
-dontwarn javax.xml.stream.**
-dontwarn org.apache.batik.**
-dontwarn org.osgi.framework.**
-dontwarn net.sf.saxon.**

# Keep rules for Apache POI and its dependencies

# Keep rules for Gson and data models
-keep class com.google.gson.** { *; }
-keep class com.penagaya.data.database.entity.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep application-specific classes
-keep class com.penagaya.util.Logger { *; }
-keep class com.penagaya.util.ErrorHandler { *; }
-keep class com.penagaya.util.AppMonitor { *; }
-keep class com.penagaya.PenagayaApplication { *; }

# Keep logging related classes
-keep class java.util.logging.** { *; }
-keep class android.util.Log { *; }

# Hapus log debug/info agar APK lebih kecil
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}

# ===== AGGRESSIVE SIZE OPTIMIZATION =====

# Remove unused code more aggressively
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-verbose

# Optimize bytecode
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification

# Remove unused attributes
-keepattributes *Annotation*,Signature,InnerClasses
-renamesourcefileattribute SourceFile

# Remove unused classes and methods
-assumenosideeffects class java.io.PrintStream {
    public void println(...);
    public void print(...);
}

# Remove unused Android classes
-dontwarn android.support.**
-dontwarn androidx.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ===== FIX FOR WORD EXPORT CRASH =====

# Keep WordprocessingML schemas

# Keep XMLBeans schemas used by POI

# Make sure inner classes aren't stripped
-keepattributes InnerClasses

# Keep all annotations and names (used in reflection)
-keepattributes *Annotation*

# Disable warnings if still unsure

# ===== FIX FOR LOG4J CRASH IN WORD EXPORT =====

# Keep Log4j classes needed by Apache POI

# Keep Log4j factory classes

# Keep Log4j manager and logger classes

# Disable warnings for Log4j

# ===== FIX FOR XMLBEANS QNAME CRASH IN WORD EXPORT =====

# Keep XMLBeans field names and internal structure

# Keep QName and related XML classes
-keep class javax.xml.namespace.QName { *; }
-keep class javax.xml.** { *; }

# Keep XMLBeans schema and type system

# Keep XMLBeans TypeSystemHolder classes
-keep class *TypeSystemHolder { *; }

# Keep field names for XMLBeans (prevents obfuscation)
-keepattributes Signature
-keepattributes *Annotation*

# Disable warnings for XMLBeans
-dontwarn javax.xml.**

# ===== FIX FOR APACHE COMMONS COMPRESS CRASH IN WORD EXPORT =====

# Keep Apache Commons Compress classes needed by POI

# Keep specific classes that might be obfuscated

# Keep constructors for Commons Compress classes
    public <init>(...);
}

# Disable warnings for Commons Compress

# ===== FIX FOR ANDROID 15+ COMPATIBILITY =====

# Keep FileProvider and related classes
-keep class androidx.core.content.FileProvider { *; }
-keep class androidx.core.content.FileProvider$SimplePathStrategy { *; }
-keep class androidx.core.content.FileProvider$PathStrategy { *; }

# Keep ContentResolver and related classes
-keep class android.content.ContentResolver { *; }
-keep class android.content.ContentValues { *; }
-keep class android.net.Uri { *; }

# Keep OutputStream and related classes
-keep class java.io.OutputStream { *; }
-keep class java.io.FileOutputStream { *; }
-keep class java.io.BufferedOutputStream { *; }

# Keep Android 15+ storage access
-keep class android.os.storage.StorageManager { *; }
-keep class android.os.storage.StorageVolume { *; }

# Keep Android 15+ document provider
-keep class android.provider.DocumentsContract { *; }
-keep class android.provider.DocumentsProvider { *; }

