# Add project specific ProGuard rules here.
# --- JNA Rules (required by Vosk offline ASR) ---
-keep class com.sun.jna.** { *; }
-dontwarn com.sun.jna.**
-keepclassmembers class * extends com.sun.jna.** {
    public *;
}

# --- Vosk Rules ---
-keep class org.vosk.** { *; }
-keepclassmembers class org.vosk.** {
    *;
}

# --- ML Kit Rules ---
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
