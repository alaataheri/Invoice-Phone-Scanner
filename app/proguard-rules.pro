# ML Kit / CameraX bring their own consumer rules, but firebase-components'
# consumer rule is only:
#   -keep class * implements com.google.firebase.components.ComponentRegistrar
# In R8 full mode that keeps the registrar class NAMES (needed for the
# manifest meta-data discovery) but NOT their no-arg constructors, which are
# only ever called reflectively by ComponentDiscovery.instantiate()
# (Class.forName(name).getDeclaredConstructor().newInstance()).
# Result on device (v1.0-1.0.3): all three ML Kit registrars
# (TextRegistrar / VisionCommonRegistrar / CommonComponentRegistrar) had no
# <init> in the dex, discovery logged "Invalid component registrar" and
# skipped them, no components were registered, and
# TextRecognition.getClient() threw NPE because the zzo component was null.
# Keep the constructors and getComponents() explicitly:
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    java.util.List getComponents();
}
-keep interface com.google.firebase.components.ComponentRegistrar {
    java.util.List getComponents();
}
