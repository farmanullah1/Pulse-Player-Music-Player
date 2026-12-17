# Proguard / R8 rules for Pulse Player

-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*
-keepattributes Signature

# Keep Room database, generated implementation, and entities
-keep class * extends androidx.room.RoomDatabase
-keep class com.pulse.player.data.db.PulseDb_Impl { *; }
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Glance widget classes and ActionCallback classes instantiated by name
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>(...);
}

# Keep Manifest-registered services/receivers and custom AudioProcessors
-keep class com.pulse.player.playback.MusicPlaybackService { *; }
-keep class com.pulse.player.playback.*TileService { *; }
-keep class com.pulse.player.playback.*AudioProcessor { *; }
-keep class com.pulse.player.data.scan.StorageReceiver { *; }

# Keep Tink / Security Crypto classes if referenced reflectively
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}

# Optional JVM / platform annotations not present on Android
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
