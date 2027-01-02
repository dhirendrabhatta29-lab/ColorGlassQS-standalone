-dontobfuscate
-dontoptimize
-dontpreverify
-dontwarn **

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Keep all Xposed module, runtime hook, companion app, and bundled library classes
-keep class dev.colorcc.** { *; }
-keep class kr.sampple.** { *; }
-keep class io.github.libxposed.** { *; }
-keep class de.robv.android.xposed.** { *; }
-keep class com.android.glassui.** { *; }
-keep class com.kyant.** { *; }
-keep class com.airbnb.lottie.** { *; }
-keep class okio.** { *; }
