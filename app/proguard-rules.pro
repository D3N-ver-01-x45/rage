# SQLCipher uses JNI, keep its classes intact.
-keep class net.zetetic.** { *; }
-keepclassmembers class net.zetetic.** { *; }

# Annotation-only class that okio (used by Lottie) mentions but never loads.
-dontwarn javax.annotation.**
