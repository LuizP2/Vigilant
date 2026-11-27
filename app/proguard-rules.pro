# Navigation type-safe routes are @Serializable; keep their serializers.
-keepclassmembers @kotlinx.serialization.Serializable class com.vigilant.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
