-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keep,includedescriptorclasses class com.ascend.workout.domain.ai.**$$serializer { *; }
-keepclassmembers class com.ascend.workout.domain.ai.** {
    *** Companion;
}
