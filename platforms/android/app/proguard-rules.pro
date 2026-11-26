-keepattributes *Annotation*
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class com.eujc.cantiques.core.model.** { *; }
