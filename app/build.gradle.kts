import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.apollo)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val anilistClientId: String = localProps.getProperty("ANILIST_CLIENT_ID", "").trim()

android {
    namespace = "dev.viko.listaanimes"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.viko.listaanimes"
        minSdk = 26
        targetSdk = 36
        versionCode = 30
        // -PtestVersionName=1.0.0 simula uma versão antiga para testar o aviso/bloqueio de atualização no celular.
        versionName = (project.findProperty("testVersionName") as String?) ?: "1.7.0-beta1"
        resourceConfigurations += listOf("pt-rBR", "pt")
        buildConfigField("String", "ANILIST_CLIENT_ID", "\"$anilistClientId\"")
        // Links opcionais da página Sobre (local.properties): repositório e apoio ao projeto.
        buildConfigField("String", "REPO_URL", "\"${localProps.getProperty("REPO_URL", "").trim()}\"")
        buildConfigField("String", "DONATE_URL", "\"${localProps.getProperty("DONATE_URL", "").trim()}\"")
        // Doação por Pix na tela Sobre (opcional; sem a chave, o botão não aparece).
        buildConfigField("String", "PIX_KEY", "\"${localProps.getProperty("PIX_KEY", "").trim()}\"")
        buildConfigField("String", "PIX_NAME", "\"${localProps.getProperty("PIX_NAME", "").trim()}\"")
        buildConfigField("String", "PIX_CITY", "\"${localProps.getProperty("PIX_CITY", "").trim()}\"")
        // Para onde vão os relatórios de erro (local.properties, fora do repositório).
        buildConfigField("String", "REPORT_EMAIL", "\"${localProps.getProperty("REPORT_EMAIL", "").trim()}\"")
        buildConfigField("long", "BUILD_TIME", "${System.currentTimeMillis()}L")
        // Commit do build, mostrado nas ferramentas de teste ("unknown" fora de um repositório git).
        val gitCommit = runCatching {
            providers.exec { commandLine("git", "rev-parse", "--short", "HEAD"); isIgnoreExitValue = true }.standardOutput.asText.get().trim()
        }.getOrNull().takeUnless { it.isNullOrEmpty() } ?: "unknown"
        buildConfigField("String", "GIT_COMMIT", "\"$gitCommit\"")
        manifestPlaceholders["authScheme"] = "listaanimes"
    }

    // Chave de release fora do repositório (local.properties). Sem ela, um clone ainda compila com a de debug.
    val releaseStore = localProps.getProperty("RELEASE_STORE_FILE", "").trim()
    signingConfigs {
        if (releaseStore.isNotEmpty()) create("release") {
            storeFile = file(releaseStore)
            storePassword = localProps.getProperty("RELEASE_STORE_PASSWORD", "")
            keyAlias = localProps.getProperty("RELEASE_KEY_ALIAS", "")
            keyPassword = localProps.getProperty("RELEASE_KEY_PASSWORD", "")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Atualizações só instalam por cima com a mesma chave: ver "Assinatura" em docs/DESENVOLVIMENTO.md.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            // Celulares são ARM; tirar x86 corta as bibliotecas nativas do ML Kit pela metade.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }
    // Robolectric lê recursos e os schemas do Room (testes de migração rodam na JVM, nunca no celular).
    testOptions { unitTests.isIncludeAndroidResources = true }
    sourceSets.getByName("debug").assets.srcDir("$projectDir/schemas")
    // Arte encomendada por apoiadores que não vai para o repositório (ex.: o ícone da Poke). Os recursos de
    // src/secret/res substituem os de mesmo nome em src/main; sem a pasta (CI, clones), fica a versão de src/main.
    if (file("src/secret/res").isDirectory) {
        sourceSets.getByName("debug").res.srcDir("src/secret/res")
        sourceSets.getByName("release").res.srcDir("src/secret/res")
    }
    // Termos de uso: o mesmo texto de docs/legal vai no app (TERMOS.md e TERMS.md na raiz dos assets).
    sourceSets.getByName("main").assets.srcDir("$rootDir/docs/legal")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi",
        )
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Nome do APK: ListaAnimes-<versão>-release.apk / ListaAnimes-<versão>-debug.apk
base.archivesName.set("Listonatha-${android.defaultConfig.versionName}")

apollo {
    service("anilist") {
        packageName.set("dev.viko.listaanimes.graphql")
        srcDir("src/main/graphql")
        mapScalarToKotlinString("CountryCode")
        mapScalarToKotlinLong("FuzzyDateInt")
        mapScalar("Json", "kotlin.Any", "com.apollographql.apollo.api.AnyAdapter")
        introspection {
            endpointUrl.set("https://graphql.anilist.co")
            schemaFile.set(file("src/main/graphql/schema.graphqls"))
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.browser)
    implementation(libs.mlkit.translate)
    implementation(libs.mlkit.language.id)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.work.runtime.ktx)
    implementation(libs.datastore.preferences)

    implementation(libs.apollo.runtime)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.zxing.core)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.gif)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.glance.appwidget)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room.testing)
}
