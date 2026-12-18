plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    // Destino Android (AGP 9).
    androidLibrary {
        namespace = "es.dam.entrena.shared"
        compileSdk = 36
        minSdk = 26
    }
    // Destino escritorio (Windows, Linux y macOS).
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.camerax.camera2)
            implementation(libs.camerax.lifecycle)
            implementation(libs.camerax.view)
            implementation(libs.mlkit.pose)
            implementation(libs.mlkit.face)                // Fase 6: sonrisa (Tema 7)
            implementation(libs.mediapipe.tasks.vision)    // Fase 6: gestos de la mano (Tema 7)
            implementation(libs.sceneview.ar)              // Fase 7: Zona RA con ARCore (Tema 8)
        }
        jvmMain.dependencies {
            implementation(libs.opencv)
            implementation(libs.vosk)                      // voz en el ordenador (Tema 5)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}
