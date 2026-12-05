-optimizationpasses 5
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-verbose
-allowaccessmodification

-repackageclasses 'a'
-flattenpackagehierarchy 'a'

-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

-keep public class com.horizon.workdeck.MainActivity
-keep public class com.horizon.workdeck.service.FloatingWindowService
-keep public class com.horizon.workdeck.service.WindowControlReceiver

-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
