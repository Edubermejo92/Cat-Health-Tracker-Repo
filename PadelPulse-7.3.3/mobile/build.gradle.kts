import java.util.Properties
import java.io.FileInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Firma leida de keystore.properties (fuera del control de versiones).
// DEBE ser el MISMO keystore que el del reloj: comparten applicationId
// y Google Play rechaza artefactos del mismo paquete firmados con claves distintas.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}
val hasKeystore = keystorePropsFile.exists()

android {
    namespace = "padelpulseapp2.netlify.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "padelpulseapp2.netlify.app"
        minSdk = 25
        targetSdk = 36
        // Serie propia del movil. Debe ser DISTINTO al del reloj, que va en la
        // misma serie x10: movil 518, reloj 5180.
        // 731: igual que la 730 (prueba interna) pero con los IDs REALES de AdMob
        versionCode = 733
        versionName = "7.3.3"
        // AdMob: ID de la app REAL de EBLDigital. La build debug lo cambia por el
        // de prueba de Google (abajo), igual que los bloques en AdsManager.kt.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-4839497814812734~7043833060"
    }

    signingConfigs {
        create("release") {
            if (hasKeystore) {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            if (hasKeystore) signingConfig = signingConfigs.getByName("release")
            // Run desde Android Studio: anuncios DE PRUEBA, nunca los reales
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasKeystore) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlin {
        jvmToolchain(11)
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    // Suscripcion PadelPulse Premium (7.2.9). La 8 es la que pide Play en 2026.
    implementation("com.android.billingclient:billing:8.0.0")
    // 7.3.0: anuncios solo en la version gratuita, y consentimiento en la UE
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
    implementation("androidx.webkit:webkit:1.12.1")
    // 7.3.3: "Continuar con Google" (Credential Manager + Sign in with Google)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // Abrir la Play Store en el reloj desde el movil ("Instalar en el reloj")
    implementation("androidx.wear:wear-remote-interactions:1.0.0")
    // Su startRemoteActivity devuelve un ListenableFuture: Guava entera, que el
    // jar suelto "listenablefuture" se sustituye por uno vacio (ver el reloj).
    implementation("com.google.guava:guava:33.3.1-android")
}

val copyLogos = tasks.register("copyLogos") {
    doLast {
        val sourceIcon = file("src/main/ic_launcher-playstore.png")
        val resDir = file("src/main/res")
        if (sourceIcon.exists()) {
            listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi").forEach { d ->
                val dir = resDir.resolve("mipmap-$d")
                dir.mkdirs()
                sourceIcon.copyTo(dir.resolve("ic_launcher.png"), overwrite = true)
                sourceIcon.copyTo(dir.resolve("ic_launcher_round.png"), overwrite = true)
            }
            resDir.resolve("drawable").mkdirs()
            sourceIcon.copyTo(resDir.resolve("drawable/logo.png"), overwrite = true)
        }
    }
}
tasks.named("preBuild") { dependsOn(copyLogos) }
