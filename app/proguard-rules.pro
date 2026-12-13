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
-keep class org.apache.poi.** { *; }
-dontwarn org.apache.poi.**
-keep class org.apache.xmlbeans.** { *; }
-dontwarn org.apache.xmlbeans.**
-keep class org.openxmlformats.** { *; }
-dontwarn org.openxmlformats.**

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
-keep class org.openxmlformats.schemas.wordprocessingml.** { *; }

# Keep XMLBeans schemas used by POI
-keep class schemasMicrosoftComOfficeWord.** { *; }
-keep class schemasOpenxmlformatsOrgWordprocessingml.** { *; }
-keep class org.apache.xmlbeans.** { *; }
-keep interface org.apache.xmlbeans.** { *; }

# Make sure inner classes aren't stripped
-keepattributes InnerClasses

# Keep all annotations and names (used in reflection)
-keepattributes *Annotation*
-keepnames class * {
    @org.apache.xmlbeans.* <methods>;
    @org.apache.xmlbeans.* <fields>;
}

# Disable warnings if still unsure
-dontwarn org.openxmlformats.schemas.wordprocessingml.**
-dontwarn org.apache.xmlbeans.**

# ===== FIX FOR LOG4J CRASH IN WORD EXPORT =====

# Keep Log4j classes needed by Apache POI
-keep class org.apache.logging.log4j.** { *; }
-keep class org.apache.logging.log4j.message.** { *; }
-keep class org.apache.logging.log4j.spi.** { *; }
-keep class org.apache.logging.log4j.status.** { *; }
-keep class org.apache.logging.log4j.util.** { *; }

# Keep Log4j factory classes
-keep class org.apache.logging.log4j.message.DefaultFlowMessageFactory { *; }
-keep class org.apache.logging.log4j.message.MessageFactory { *; }
-keep class org.apache.logging.log4j.message.MessageFactory2 { *; }

# Keep Log4j manager and logger classes
-keep class org.apache.logging.log4j.LogManager { *; }
-keep class org.apache.logging.log4j.Logger { *; }
-keep class org.apache.logging.log4j.spi.AbstractLogger { *; }
-keep class org.apache.logging.log4j.status.StatusLogger { *; }

# Disable warnings for Log4j
-dontwarn org.apache.logging.log4j.**

# ===== FIX FOR XMLBEANS QNAME CRASH IN WORD EXPORT =====

# Keep XMLBeans field names and internal structure
-keepclassmembers class org.apache.xmlbeans.** {
    *;
}

# Keep QName and related XML classes
-keep class javax.xml.namespace.QName { *; }
-keep class javax.xml.** { *; }

# Keep XMLBeans schema and type system
-keep class org.apache.xmlbeans.impl.schema.** { *; }
-keep class org.apache.xmlbeans.metadata.** { *; }
-keep class org.apache.poi.schemas.** { *; }

# Keep XMLBeans TypeSystemHolder classes
-keep class *TypeSystemHolder { *; }

# Keep field names for XMLBeans (prevents obfuscation)
-keepattributes Signature
-keepattributes *Annotation*

# Disable warnings for XMLBeans
-dontwarn javax.xml.**

# ===== FIX FOR APACHE COMMONS COMPRESS CRASH IN WORD EXPORT =====

# Keep Apache Commons Compress classes needed by POI
-keep class org.apache.commons.compress.** { *; }
-keep class org.apache.commons.compress.archivers.** { *; }
-keep class org.apache.commons.compress.archivers.zip.** { *; }

# Keep specific classes that might be obfuscated
-keep class org.apache.commons.compress.archivers.zip.AsiExtraField { *; }
-keep class org.apache.commons.compress.archivers.zip.ExtraFieldUtils { *; }
-keep class org.apache.commons.compress.archivers.zip.ZipArchiveEntry { *; }
-keep class org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream { *; }

# Keep constructors for Commons Compress classes
-keepclassmembers class org.apache.commons.compress.archivers.zip.** {
    public <init>(...);
}

# Disable warnings for Commons Compress
-dontwarn org.apache.commons.compress.**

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

