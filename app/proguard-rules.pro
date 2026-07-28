# Keep JavaScript bridge annotations if a future audited bridge is added.
-keepattributes *Annotation*
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
# Hilt / Room are protected by their consumer rules.
