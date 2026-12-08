configurations.configureEach {
  // Material3 1.5.0 matches Compose 1.13's CustomStyleScope ABI. Alpha18 does not.
  resolutionStrategy.force(
    "androidx.compose.material3:material3:1.5.0",
    "androidx.compose.material3:material3-android:1.5.0",
  )
  resolutionStrategy.dependencySubstitution {
    substitute(module("io.github.yuroyami:libmpvkt-native-android"))
      .using(module("com.aslns.ambientnoise:mpv-native:0.3.0"))
  }
}
