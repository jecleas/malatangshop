# Keep the saved-game classes so old saves still load after shrinking.
-keep @kotlinx.serialization.Serializable class com.malatangshop.** { *; }
-keepclassmembers class com.malatangshop.** { *** Companion; *** serializer(...); }
