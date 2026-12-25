import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.serialization)
}

val hasAndroidSdk = !System.getenv("ANDROID_HOME").isNullOrBlank() ||
    !System.getenv("ANDROID_SDK_ROOT").isNullOrBlank() ||
    rootProject.file("local.properties").let { it.exists() && it.readText().contains("sdk.dir") }

val isWebOnly = System.getenv("VERCEL") == "1" ||
    providers.gradleProperty("webOnly").map { it.toBoolean() }.getOrElse(false) ||
    !hasAndroidSdk

if (!isWebOnly) {
    apply(plugin = "com.android.application")
}

kotlin {
    if (!isWebOnly) {
        androidTarget {
            compilations.all {
                kotlinOptions {
                    jvmTarget = "17"
                }
            }
        }
    }
    
    js(IR) {
        moduleName = "composeApp"
        browser {
            webpackTask {
                sourceMaps = false
            }
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    targets.configureEach {
        compilations.configureEach {
            compilerOptions.configure {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)


            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }

        if (!isWebOnly) {
            val androidMain by getting {
                dependencies {
                    implementation(libs.androidx.activity.compose)
                    implementation(libs.ktor.client.okhttp)
                    implementation(libs.play.services.maps)
                }
            }
        }

        val jsMain by getting {
            dependencies {
            }
        }
    }
}

if (!isWebOnly) {
    extensions.configure<ApplicationExtension>("android") {
        namespace = "tz.mtanav"
        compileSdk = 34

        defaultConfig {
            applicationId = "tz.mtanav"
            minSdk = 24
            targetSdk = 34
            versionCode = 1
            versionName = "1.0.0"
        }

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}

// Alias for wasmJsBrowserDevelopmentRun -> jsBrowserDevelopmentRun
tasks.register("wasmJsBrowserDevelopmentRun") {
    group = "kotlin browser"
    description = "Alias to launch development webpack server"
    dependsOn("jsBrowserDevelopmentRun")
}

// Automatically extract the matching skiko.js and skiko.wasm from the project's
// Skiko dependency into jsMain/resources so runtime WASM bindings are 100% in sync.
val unpackSkikoTask = tasks.register("unpackSkiko") {
    doLast {
        val skikoJar = configurations.findByName("jsCompileClasspath")?.files?.find {
            it.name.contains("skiko") && (it.name.endsWith(".jar") || it.name.endsWith(".klib"))
        }
        if (skikoJar != null) {
            copy {
                from(zipTree(skikoJar))
                into(file("src/jsMain/resources"))
                include("skiko.js", "skiko.wasm")
                include("**/skiko.js", "**/skiko.wasm")
                includeEmptyDirs = false
                eachFile {
                    path = name
                }
            }
        }
    }
}

tasks.matching { it.name.contains("ProcessResources") || it.name.contains("Webpack") }.configureEach {
    dependsOn(unpackSkikoTask)
}
