// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.koin.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.spotless) apply false
    kotlin("plugin.serialization") version "2.4.20" apply false
    alias(libs.plugins.android.room) apply false
}

subprojects {
    apply(plugin = "com.diffplug.spotless")
    configure<com.diffplug.gradle.spotless.SpotlessExtension> {
        kotlin {
            target("**/*.kt")
            targetExclude("${layout.buildDirectory}/**/*.kt")
            ktlint()
            // compose functions start with a capital letter
            suppressLintsFor {
                step = "ktlint"
                shortCode = "standard:function-naming"
            }
            // I don't care about having a single class inside a file with a different name
            suppressLintsFor {
                step = "ktlint"
                shortCode = "standard:filename"
            }
            // 140 characters limit is stupid, what are you buying widescreens for?
            suppressLintsFor {
                step = "ktlint"
                shortCode = "standard:max-line-length"
            }
        }
        kotlinGradle {
            target("*.gradle.kts")
            targetExclude("${layout.buildDirectory}/**/*.kt")
            ktlint()
        }
    }

    // Release signing reads environment variables first (CI, mise), then the same keys from local.properties,
    // so Android Studio can sign and run release builds without being started through mise:
    //   KEYSTORE=/path/to/release.keystore, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD (foss, GITHUB_* also accepted)
    //   PLAYSTORE_KEYSTORE, PLAYSTORE_KEYSTORE_PASSWORD, PLAYSTORE_KEY_ALIAS, PLAYSTORE_KEY_PASSWORD (playstore)
    pluginManager.withPlugin("com.android.application") {
        val localProperties =
            java.util.Properties().apply {
                providers
                    .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
                    .asText
                    .orNull
                    ?.let { load(it.reader()) }
            }

        fun signingValue(vararg names: String): String? =
            names.firstNotNullOfOrNull { providers.environmentVariable(it).orNull }
                ?: names.firstNotNullOfOrNull { localProperties.getProperty(it)?.takeIf(String::isNotBlank) }

        val debugKeystore = rootProject.file("debug.jks")
        val githubKeystore = signingValue("GITHUB_KEYSTORE", "KEYSTORE")?.let(rootProject::file)
        val playstoreKeystore = signingValue("PLAYSTORE_KEYSTORE")?.let(rootProject::file)

        configure<com.android.build.api.dsl.ApplicationExtension> {
            signingConfigs {
                getByName("debug") {
                    if (debugKeystore.exists()) {
                        storeFile = debugKeystore
                        storePassword = "android"
                        keyAlias = "androiddebugkey"
                        keyPassword = "android"
                    }
                }
                create("githubRelease") {
                    if (githubKeystore?.exists() == true) {
                        storeFile = githubKeystore
                        storePassword = signingValue("GITHUB_KEYSTORE_PASSWORD", "KEYSTORE_PASSWORD")
                        keyAlias = signingValue("GITHUB_KEY_ALIAS", "KEY_ALIAS")
                        keyPassword = signingValue("GITHUB_KEY_PASSWORD", "KEY_PASSWORD")
                    }
                }
                create("playstoreRelease") {
                    if (playstoreKeystore?.exists() == true) {
                        storeFile = playstoreKeystore
                        storePassword = signingValue("PLAYSTORE_KEYSTORE_PASSWORD")
                        keyAlias = signingValue("PLAYSTORE_KEY_ALIAS")
                        keyPassword = signingValue("PLAYSTORE_KEY_PASSWORD")
                    }
                }
            }

            productFlavors.configureEach {
                when (name) {
                    "foss" -> {
                        if (githubKeystore?.exists() == true) {
                            signingConfig = signingConfigs.getByName("githubRelease")
                        }
                    }
                    "playstore" -> {
                        if (playstoreKeystore?.exists() == true) {
                            signingConfig = signingConfigs.getByName("playstoreRelease")
                        }
                    }
                }
            }

            buildTypes {
                getByName("debug") {
                    if (debugKeystore.exists()) {
                        signingConfig = signingConfigs.getByName("debug")
                    }
                    versionNameSuffix = "-dev"
                    applicationIdSuffix = ".debug"
                }
            }
        }
    }
}