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
