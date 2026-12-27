-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Firestore, Room, and app data models & enums
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep WebRTC JNI classes called from native libjingle_peerconnection_so.so
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# Firebase / Auth / Credentials / RuStore / OkHttp compatibility
-dontwarn javax.annotation.**
-dontwarn javax.naming.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn ru.rustore.**
-keep class ru.rustore.** { *; }
