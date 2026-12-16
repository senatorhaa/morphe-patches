-dontobfuscate
-dontoptimize
-keepattributes *
# The patch calls these classes by name and rewrites WeatherBridge method bodies.
-keep class dev.senatorhaa.extension.** {
  *;
}
