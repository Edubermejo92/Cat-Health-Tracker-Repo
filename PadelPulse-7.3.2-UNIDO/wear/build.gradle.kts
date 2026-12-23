import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Firma leida de keystore.properties (fuera del control de versiones).
// Si el fichero no existe, el release sale SIN firmar y puedes usar
// Build > Generate Signed App Bundle, que pide el keystore a mano.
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
        minSdk = 30
        targetSdk = 36
        // IMPORTANTE: reloj y movil comparten applicationId, asi que Google Play
        // exige versionCode DISTINTO en cada uno. El del reloj va en su propia
        // serie -el del movil x10- y siempre por encima: movil 518, reloj 5180.
        versionCode = 7320
        versionName = "7.3.2"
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
        }
        release {
            if (hasKeystore) signingConfig = signingConfigs.getByName("release")
            // SIN R8, igual que el movil. Con la minificacion activada la version
            // de Play (release) se cerraba nada mas abrirla, mientras que la
            // instalada desde Android Studio (debug, sin R8) abria bien: el
            // optimizador quitaba o renombraba algo que se usa al arrancar.
            // Lo que se ahorra en tamaño no compensa una app que no abre.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation(libs.play.services.wearable)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation("androidx.core:core-ktx:1.12.0")
    // 7.3.2: SIN Google Play Billing en el reloj. La 7290 lo llevaba y se
    // cerraba al abrirla; el Premium lo dice el movil (WatchPremium).
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    // Actividad en curso: obligatoria para pasar la revision de Wear OS
    implementation("androidx.wear:wear-ongoing:1.0.0")
    // Abrir la pantalla de inicio de sesion en el movil desde el reloj
    // (Sincronizacion > Iniciar sesion): la forma oficial de Wear OS
    implementation("androidx.wear:wear-remote-interactions:1.0.0")
    // Tile del marcador (carrusel de tiles): el partido de un vistazo sin
    // abrir la app. protolayout es con lo que se dibuja el tile.
    // tiles 1.5.0+ arregla la SecurityException al pedir que se refresque el
    // tile con targetSdk > 34; 1.6.2 y protolayout 1.4.2 son la pareja estable
    // que publica Google junta (piden compileSdk 35+ y minSdk 23+).
    implementation("androidx.wear.tiles:tiles:1.6.2")
    implementation("androidx.wear.protolayout:protolayout:1.4.2")
    // Modo ambiente: con la muñeca bajada el marcador sigue en pantalla en
    // version de bajo consumo, en vez de volver a la esfera
    implementation("androidx.wear:wear:1.3.0")
    // QR de "Invita a un amigo": solo el codificador, sin camara ni vistas
    implementation("com.google.zxing:core:3.5.3")
    // Entreno propio mientras se juega: evita la deteccion automatica del reloj
    implementation("androidx.health:health-services-client:1.0.0-beta03")
    // health-services-client devuelve ListenableFuture pero trae Guava como
    // "implementation" (no "api"): no llega al classpath de compilacion.
    // OJO: el jar suelto "listenablefuture:1.0" NO sirve. Guava fija ese
    // artefacto a la version "9999.0-empty-to-avoid-conflict-with-guava",
    // un jar VACIO, y el plugin de Android copia las versiones de ejecucion
    // al classpath de compilacion: el 1.0 se cambia por el vacio y falla
    // compileReleaseKotlin con "Unresolved reference ListenableFuture".
    // Guava entera no tiene ese problema. Sin R8 ocupa unos MB de mas, que
    // en el reloj no importan.
    implementation("com.google.guava:guava:33.3.1-android")
}
