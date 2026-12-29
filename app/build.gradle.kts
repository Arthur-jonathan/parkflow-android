plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "br.fatecgru.gesto_de_estacionamento"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "br.fatecgru.gesto_de_estacionamento"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    
    // Comentário: Room removido, usando Retrofit para falar com a API Spring
    implementation(libs.retrofit)
    implementation(libs.converter.gson)

    // Comentário: CameraX para tirar fotos e ler o QR Code
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    // Comentário: ZXing para gerar imagens de QR Code
    implementation(libs.zxing.core)

    // Comentário: Biblioteca para conversar com impressora térmica Bluetooth usando comandos ESC/POS
    implementation(libs.escpos.printer)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}