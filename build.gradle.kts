import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKmpLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinxSerialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.google.services) apply false
}

val versionPropertiesFile = rootProject.file("version.properties")
val versionProperties = Properties()
if (versionPropertiesFile.exists()) {
    versionPropertiesFile.inputStream().use(versionProperties::load)
}

val defaultVersionCode = versionProperties.getProperty("ANDROID_VERSION_CODE")?.toIntOrNull() ?: 2
val defaultVersionName = versionProperties.getProperty("ANDROID_VERSION_NAME") ?: "1.0.1"
val explicitVersionCode = providers.gradleProperty("ANDROID_VERSION_CODE").orNull?.toIntOrNull()
val explicitVersionName = providers.gradleProperty("ANDROID_VERSION_NAME").orNull
val autoIncrementVersion = providers.gradleProperty("AUTO_INCREMENT_VERSION").orNull?.toBoolean() ?: true
val isReleaseTaskRequested =
    gradle.startParameter.taskNames.any { taskName ->
        taskName.contains("bundleRelease") || taskName.contains("assembleRelease")
    }

val resolvedVersionCode =
    when {
        explicitVersionCode != null -> explicitVersionCode
        isReleaseTaskRequested && autoIncrementVersion -> defaultVersionCode + 1
        else -> defaultVersionCode
    }
val resolvedVersionName = explicitVersionName ?: defaultVersionName

extra["ofcapp.androidVersionCode"] = resolvedVersionCode
extra["ofcapp.androidVersionName"] = resolvedVersionName

fun escapeKotlinString(value: String): String = value.replace("\\", "\\\\").replace("\"", "\\\"")

val iosProjectFile = rootProject.file("iosApp/iosApp.xcodeproj/project.pbxproj")
val androidVersionNameForDisplay = versionProperties.getProperty("ANDROID_VERSION_NAME") ?: resolvedVersionName
val iosVersionNameForDisplay =
    iosProjectFile
        .takeIf { it.exists() }
        ?.readText()
        ?.let { content ->
            Regex("""MARKETING_VERSION\s*=\s*([^;]+);""")
                .find(content)
                ?.groupValues
                ?.getOrNull(1)
                ?.trim()
                ?.trim('"')
        }
        ?: resolvedVersionName

val generatedAppVersionFile =
    rootProject.file("shared/src/commonMain/kotlin/com/example/ofcapp/config/AppVersionValues.kt")
generatedAppVersionFile.parentFile.mkdirs()
generatedAppVersionFile.writeText(
    buildString {
        appendLine("package com.example.ofcapp.config")
        appendLine()
        appendLine("const val ANDROID_APP_VERSION_NAME = \"${escapeKotlinString(androidVersionNameForDisplay)}\"")
        appendLine("const val IOS_APP_VERSION_NAME = \"${escapeKotlinString(iosVersionNameForDisplay)}\"")
        appendLine("const val DESKTOP_APP_VERSION_NAME = \"-\"")
    },
)

if (isReleaseTaskRequested && autoIncrementVersion && explicitVersionCode == null) {
    versionProperties.setProperty("ANDROID_VERSION_CODE", resolvedVersionCode.toString())
    versionProperties.setProperty("ANDROID_VERSION_NAME", resolvedVersionName)
    versionPropertiesFile.outputStream().use { versionProperties.store(it, "Managed by Gradle release automation") }
    println("[versioning] ANDROID_VERSION_CODE automatisch auf $resolvedVersionCode erhoeht")
}