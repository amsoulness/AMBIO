configurations.configureEach {
  // Synkplay only uses Material3's theme model; retain Echo's original control APIs.
  resolutionStrategy.force(
    "androidx.compose.material3:material3:1.5.0-alpha18",
    "androidx.compose.material3:material3-android:1.5.0-alpha18",
  )
  resolutionStrategy.dependencySubstitution {
    substitute(module("io.github.yuroyami:libmpvkt-native-android"))
      .using(module("com.aslns.ambientnoise:mpv-native:0.3.0"))
  }
}
