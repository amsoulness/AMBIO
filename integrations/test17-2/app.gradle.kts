import java.util.jar.JarInputStream as AmbientJarInputStream
import java.util.zip.ZipFile as AmbientZipFile
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.exists()) {
  localProperties.load(localPropertiesFile.inputStream())
}

plugins {
  id("com.android.application")
  alias(libs.plugins.hilt)
  alias(libs.plugins.kotlin.ksp)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.protobufPlugin)
}

// vivo OriginOS Atomic Island only shows apps whose package name is on a list hardcoded in
// com.vivo.musicwidgetmix. Build with -PvivoIslandPackage=<listed package> (for example
// com.spotify.music, tested on OriginOS 7 / India) to install Echo under that package.
val vivoIslandPackage = project.findProperty("vivoIslandPackage")?.toString()?.takeIf { it.isNotBlank() }

// google-services.json only matches the default package, so skip Firebase for vivo builds.
val hasGoogleServicesConfig = false // Ambient FOSS builds do not use the upstream Firebase project.

if (hasGoogleServicesConfig) {
  apply(plugin = "com.google.gms.google-services")
  apply(plugin = "com.google.firebase.crashlytics")
}

android {
  namespace = "echo.music.iad1tya"
  compileSdk = 37
  compileSdkMinor = 2
  ndkVersion = "28.2.13676358"

  defaultConfig {
    applicationId = "com.aslns.ambientnoise"
    minSdk = 26
    targetSdk = 36
    val masterApiUrl=providers.gradleProperty("AMBIO_MASTER_API_URL").orNull?:System.getenv("AMBIO_MASTER_API_URL")?:localProperties.getProperty("AMBIO_MASTER_API_URL", "")
    buildConfigField("String","AMBIO_MASTER_API_URL","\""+masterApiUrl.replace("\\","\\\\").replace("\"","\\\"")+"\"")
    versionCode = 199
    versionName = "0.1.0-test.17.7"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    vectorDrawables.useSupportLibrary = true

    // Supply Last.fm credentials through local Gradle properties or the environment.
    val lastFmKey = providers.gradleProperty("LASTFM_API_KEY").orNull
      ?: System.getenv("LASTFM_API_KEY")
      ?: localProperties.getProperty("LASTFM_API_KEY", "")
    val lastFmSecret = providers.gradleProperty("LASTFM_SECRET").orNull
      ?: System.getenv("LASTFM_SECRET")
      ?: localProperties.getProperty("LASTFM_SECRET", "")

    buildConfigField("String", "LASTFM_API_KEY", "\"$lastFmKey\"")
    buildConfigField("String", "LASTFM_SECRET", "\"$lastFmSecret\"")

    // GitHub OAuth keys
    val githubClientId =
      localProperties.getProperty("GH_CLIENT_ID") ?: System.getenv("GH_CLIENT_ID") ?: ""
    val githubClientSecret =
      localProperties.getProperty("GH_CLIENT_SECRET") ?: System.getenv("GH_CLIENT_SECRET") ?: ""
    buildConfigField("String", "GH_CLIENT_ID", "\"$githubClientId\"")
    buildConfigField("String", "GH_CLIENT_SECRET", "\"$githubClientSecret\"")

    buildConfigField(
      "String",
      "FLOW_NEURO_BASE_URL",
      project.findProperty("FLOW_NEURO_BASE_URL")?.toString()?.let { "\"$it\"" }
        ?: "\"https://api.flowneuroengine.com\"",
    )
    buildConfigField(
      "String",
      "FLOW_NEURO_API_KEY",
      project.findProperty("FLOW_NEURO_API_KEY")?.toString()?.let { "\"$it\"" } ?: "\"\"",
    )

    // add nightly build label support
    val isNightly = project.hasProperty("nightly") && project.property("nightly") == "true"
    buildConfigField("Boolean", "IS_NIGHTLY", isNightly.toString())

    val discordApplicationId = "1518210534070292541"
    val discordApplicationIdLong = 1518210534070292541L
    val discordRedirectScheme = "discord-$discordApplicationId"

    buildConfigField("String", "DISCORD_APPLICATION_ID", "\"$discordApplicationId\"")
    buildConfigField("long", "DISCORD_APPLICATION_ID_LONG", "${discordApplicationIdLong}L")
    buildConfigField("String", "DISCORD_REDIRECT_SCHEME", "\"$discordRedirectScheme\"")
    manifestPlaceholders["discordRedirectScheme"] = discordRedirectScheme
  }

  flavorDimensions += listOf("abi", "variant")
  productFlavors {
    // FOSS variant (default) - F-Droid compatible, no Google Play Services
    create("foss") {
      dimension = "variant"
      isDefault = true
      buildConfigField("Boolean", "CAST_AVAILABLE", "false")
    }

    // GMS variant - with Google Cast support (requires Google Play Services)
    create("gms") {
      dimension = "variant"
      buildConfigField("Boolean", "CAST_AVAILABLE", "true")
    }

    create("universal") {
      // Universal phone APK omits emulator-only x86_64 native libraries to reduce download size.
      ndk { abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a")) }
      dimension = "abi"
      buildConfigField("String", "ARCHITECTURE", "\"universal\"")
    }
    create("arm64") {
      dimension = "abi"
      buildConfigField("String", "ARCHITECTURE", "\"arm64\"")
      ndk { abiFilters.add("arm64-v8a") }
    }
    create("armeabi") {
      dimension = "abi"
      buildConfigField("String", "ARCHITECTURE", "\"armeabi\"")
      ndk { abiFilters.add("armeabi-v7a") }
    }
    create("x86") {
      dimension = "abi"
      buildConfigField("String", "ARCHITECTURE", "\"x86\"")
      ndk { abiFilters.add("x86") }
    }
    create("x86_64") {
      dimension = "abi"
      buildConfigField("String", "ARCHITECTURE", "\"x86_64\"")
      ndk { abiFilters.add("x86_64") }
    }
  }

  signingConfigs {
    create("persistentDebug") {
      storeFile = file("persistent-debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
    create("release") {
      val keystoreFile = rootProject.file("keystore.jks")
      if (keystoreFile.exists()) {
        storeFile = keystoreFile
      } else {
        val localKeystore = file("keystore/release.keystore")
        if (localKeystore.exists()) storeFile = localKeystore
      }
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS")
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    getByName("debug") {
      keyAlias = "androiddebugkey"
      keyPassword = "android"
      storePassword = "android"
      storeFile = file("${System.getProperty("user.home")}/.android/debug.keystore")
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      isCrunchPngs = false
      isDebuggable = false
      val releaseSigningConfig =
        if (
          rootProject.file("keystore.jks").exists() || file("keystore/release.keystore").exists()
        ) {
          signingConfigs.getByName("release")
        } else {
          signingConfigs.getByName("debug")
        }
      releaseSigningConfig.enableV2Signing = true
      releaseSigningConfig.enableV3Signing = true
      signingConfig = releaseSigningConfig
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      buildConfigField("String", "ARCHITECTURE", "\"release\"")
    }
    debug {
      // The island matches the exact package name, so no suffix for vivo builds.
      applicationIdSuffix = null
      isDebuggable = true
      signingConfig = signingConfigs.getByName("debug")
      buildConfigField("String", "ARCHITECTURE", "\"debug\"")
    }
  }

  compileOptions {
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  kotlin {
    jvmToolchain(21)
    compilerOptions {
      freeCompilerArgs.add("-Xannotation-default-target=param-property")
      jvmTarget.set(JvmTarget.JVM_21)
    }
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }

  lint {
    lintConfig = file("lint.xml")
    warningsAsErrors = false
    abortOnError = false
    checkDependencies = false
  }

  androidResources { generateLocaleConfig = true }

  packaging {
    jniLibs {
      useLegacyPackaging = true
      keepDebugSymbols +=
        listOf("**/libandroidx.graphics.path.so", "**/libdatastore_shared_counter.so")
    }
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "META-INF/NOTICE.md"
      excludes += "META-INF/CONTRIBUTORS.md"
      excludes += "META-INF/LICENSE.md"
      excludes += "META-INF/INDEX.LIST"
      excludes += "META-INF/io.netty.versions.properties"
      excludes += "META-INF/DEPENDENCIES"
    }
  }
}

protobuf {
  protoc { artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}" }
  generateProtoTasks {
    all().forEach { task ->
      task.builtins {
        create("java") { option("lite") }
        create("kotlin") { option("lite") }
      }
    }
  }
}

ksp {}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  compilerOptions {
    freeCompilerArgs.addAll("-opt-in=kotlin.RequiresOptIn")
    suppressWarnings.set(false)
  }
}

dependencies {
  implementation("nl.dionsegijn:konfetti-compose:2.2.0")

  implementation(project(":core"))
  implementation(project(":playback"))
  implementation(project(":audio-dsp"))
  implementation(project(":dsp-core"))
  implementation(project(":usbaudio"))

  // Firebase - GMS flavor only (excluded from F-Droid / FOSS builds)
  "gmsImplementation"(platform("com.google.firebase:firebase-bom:35.2.0"))
  "gmsImplementation"("com.google.firebase:firebase-analytics")
  "gmsImplementation"("com.google.firebase:firebase-crashlytics")

  // GMS Location Services for high-accuracy weather AI context
  "gmsImplementation"(libs.play.services.location)

  implementation(libs.haze)
  implementation(libs.guava)
  implementation(libs.coroutines.guava)
  implementation(libs.concurrent.futures)

  implementation(libs.activity)
  implementation(libs.hilt.navigation)
  implementation(libs.datastore)

  implementation(libs.compose.runtime)
  implementation(libs.compose.foundation)
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.util)
  implementation(libs.compose.ui.tooling)
  implementation(libs.compose.animation)
  implementation(libs.compose.reorderable)

  implementation(libs.viewmodel)
  implementation(libs.viewmodel.compose)
  implementation(libs.lifecycle.process)

  implementation(libs.material3)
  implementation(libs.androidx.adaptive)
  implementation(libs.androidx.adaptive.layout)
  implementation(libs.androidx.adaptive.navigation)
  implementation(libs.palette)
  implementation(libs.materialKolor)

  implementation(libs.appcompat)
  implementation(libs.webkit)

  implementation(libs.coil)
  implementation(libs.coil.network.okhttp)

  implementation(libs.ucrop)

  implementation(libs.shimmer)

  implementation(libs.media3)
  implementation(libs.media3.session)
  implementation(libs.media3.hls)
  implementation(libs.media3.ui)
  implementation(libs.media3.okhttp)
  implementation(libs.media3.cronet)
  implementation("com.google.android.gms:play-services-cronet:18.0.1")

  // Google Cast - only included in GMS flavor (not available in F-Droid/FOSS builds)
  "gmsImplementation"(libs.mediarouter)
  "gmsImplementation"(libs.cast.framework)

  implementation(libs.room.runtime)
  implementation(libs.kuromoji.ipadic)
  implementation(libs.tinypinyin)

  implementation(libs.room.ktx)

  implementation(libs.apache.lang3)

  implementation(libs.hilt)
  ksp(libs.hilt.compiler)
  ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")
  annotationProcessor("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")

  implementation(project(":innertube"))
  implementation("com.github.MetrolistGroup.innertubex:innertubex-android:v0.7.0")

  implementation(project(":lyrics"))
  implementation(project(":kugou"))
  implementation(project(":lrclib"))
  implementation(project(":betterlyrics"))
  implementation(project(":simpmusic"))
  implementation(project(":youlyplus"))
  implementation(project(":canvas"))
  implementation(project(":shazamkit"))
  implementation(project(":artistvideo"))
  implementation(project(":applecanvas"))
  implementation(project(":echomusiccanvas"))
  implementation(project(":paxsenixlyrics"))
  implementation(project(":unison"))

  implementation(libs.ktor.client.core)
  implementation(libs.retrofit)
  implementation(libs.retrofit.gson)
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.content.negotiation)
  implementation(libs.ktor.serialization.json)

  // Protobuf for message serialization (lite version for Android)
  implementation(libs.protobuf.javalite)
  implementation(libs.protobuf.kotlin.lite)

  coreLibraryDesugaring(libs.desugaring)
  implementation(libs.timber)
  implementation(libs.smoothCorner)
  implementation(libs.lottie.compose)
  implementation("androidx.compose.material:material-icons-extended:1.7.8")
  implementation(libs.work.runtime.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.ffmpeg.kit.audio)
  implementation("io.github.dokar3:quickjs-kt-android:1.0.14")
  implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
}

dependencies {
  implementation("com.aslns.ambientnoise:synkplay-android:0.27.1")
}

configurations.configureEach {
  resolutionStrategy.force("androidx.compose.material3:material3:1.5.0", "androidx.compose.material3:material3-android:1.5.0")
}
configurations.configureEach {
  resolutionStrategy.dependencySubstitution {
    substitute(module("io.github.yuroyami:libmpvkt-native-android")).using(module("com.aslns.ambientnoise:mpv-native:0.3.0"))
  }
}
android.buildTypes.getByName("release").proguardFiles("ambient-watch-proguard.pro")



// Checks the actual resolved binaries, not only the declared catalog versions.
tasks.register("ambientVerifyUiCompatibility") {
  doLast {
    val artifacts = configurations.getByName("universalFossReleaseRuntimeClasspath").incoming.artifactView {
      componentFilter { id ->
        id is org.gradle.api.artifacts.component.ModuleComponentIdentifier &&
          ((id.group == "androidx.compose.material3" && id.module == "material3-android") ||
           (id.group == "androidx.compose.foundation" && id.module == "foundation-android"))
      }
      attributes.attribute(org.gradle.api.attributes.Attribute.of("artifactType", String::class.java), "aar")
    }.artifacts.artifacts
    val material = artifacts.single { (it.id.componentIdentifier as org.gradle.api.artifacts.component.ModuleComponentIdentifier).module == "material3-android" }
    val foundation = artifacts.single { (it.id.componentIdentifier as org.gradle.api.artifacts.component.ModuleComponentIdentifier).module == "foundation-android" }
    val materialId = material.id.componentIdentifier as org.gradle.api.artifacts.component.ModuleComponentIdentifier
    val foundationId = foundation.id.componentIdentifier as org.gradle.api.artifacts.component.ModuleComponentIdentifier
    check(materialId.version == "1.5.0") { "Unexpected Material3 runtime: $materialId" }
    check(foundationId.version == "1.13.0") { "Unexpected Compose Foundation runtime: $foundationId" }
    fun classBytes(aar: java.io.File, name: String): ByteArray {
      AmbientZipFile(aar).use { archive ->
        AmbientJarInputStream(archive.getInputStream(archive.getEntry("classes.jar"))).use { jar ->
          while (true) {
            val entry = jar.nextJarEntry ?: break
            if (entry.name == name) return jar.readBytes()
          }
        }
      }
      error("Missing runtime class: $name")
    }
    val scopeSignature = "(Landroidx/compose/foundation/style/CustomStyleScope;)V"
    val style = classBytes(foundation.file, "androidx/compose/foundation/style/CustomStyle.class").toString(Charsets.ISO_8859_1)
    check(style.contains(scopeSignature)) { "Unexpected Style.applyStyle runtime signature" }
    val field = classBytes(material.file, "androidx/compose/material3/OutlinedTextFieldDefaults.class").toString(Charsets.ISO_8859_1)
    check(!field.contains("(Landroidx/compose/foundation/style/StyleScope;)V")) {
      "OutlinedTextField still contains the incompatible StyleScope call from the preview 2 crash"
    }
    println("Verified resolved Compose 1.13 / Material3 1.5 runtime and absence of the reported incompatible call.")
  }
}

// Direct universal FOSS variant policy; no external version/init override.
androidComponents {
 beforeVariants(selector().all()){variant->variant.enable=variant.name=="universalFossDebug"||variant.name=="universalFossRelease"}
}
