# kotlinx.serialization: keep the generated serializers + Companion for our
# @Serializable models (Game, GameMetadataCache, GamepadLayoutSchema) so R8 can't
# strip/rename them. The runtime library ships the rest of the rules itself.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class dev.dfd.xenolith.** {
    static ** Companion;
    *** serializer(...);
}
-keep,includedescriptorclasses class dev.dfd.xenolith.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class dev.dfd.x360.** {
    static ** Companion;
    *** serializer(...);
}
-keep,includedescriptorclasses class dev.dfd.x360.**$$serializer { *; }

# Gson
-keepattributes Signature
-keepattributes RuntimeVisibleAnnotations
-keepattributes *Annotation*

# Retrofit API models
-keep class dev.dfd.xenolith.updater.GithubRelease { *; }
-keep class dev.dfd.xenolith.updater.GithubAsset { *; }
-keep interface dev.dfd.xenolith.updater.GithubApi { *; }

# App-side JNI entry points & manifest components
-keep class dev.dfd.xenolith.XenolithApp { *; }
-keepclasseswithmembers class dev.dfd.xenolith.driver.DriverProbeActivity {
    native <methods>;
}

# JNI keeps for :emulator-core come from its consumer-rules.pro automatically.
