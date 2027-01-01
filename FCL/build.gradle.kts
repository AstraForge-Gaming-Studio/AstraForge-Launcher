import com.android.build.api.variant.FilterConfiguration.FilterType.ABI
import com.android.build.gradle.tasks.MergeSourceSetFolders
import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.time.Duration
import java.util.Date
import java.util.HexFormat
import java.util.Properties
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    id("checkstyle")
}

checkstyle {
    // 规则集 config/checkstyle/checkstyle.xml 与 Android Studio 默认格式对齐，仅检查 Java 代码
    toolVersion = "10.12.5"
    configFile = rootProject.file("config/checkstyle/checkstyle.xml")
}

// AGP 不提供 Java 插件的 SourceSetContainer，checkstyle 插件不会自动创建任务，
// 因此手动注册 checkstyle 任务，检查范围为主源码目录的 Java 文件
tasks.register<Checkstyle>("checkstyle") {
    description = "Run checkstyle on the FCL Java sources."
    group = "verification"
    source(layout.projectDirectory.dir("src/main/java"))
    include("**/*.java")
    classpath = files()
    maxErrors = 0
    maxWarnings = 0
}

// Sentrix is a built-in renderer, but its binaries are resolved and verified at
// execution time instead of being committed as an opaque, potentially stale APK.
// The latest stable GitHub release must provide a SHA-256 asset digest; missing
// metadata or a checksum mismatch fails the build rather than using a stale file.
// For an offline build, provide the APK and explicit metadata together:
// -PsentrixApk=... -PsentrixRendererVersion=... -PsentrixRendererSha256=...
val sentrixReleaseApiUrl = "https://api.github.com/repos/AstraForge-Gaming-Studio/Sentrix-Render/releases/latest"
val sentrixOutputDir = layout.buildDirectory.dir("generated/sentrix").get().asFile
val sentrixCachedApk = layout.buildDirectory.dir("sentrix/Sentrix-latest.apk").get().asFile
val sentrixApkProperty = providers.gradleProperty("sentrixApk").orNull
    ?: System.getProperty("sentrixApk")
val suppliedSentrixApk = sentrixApkProperty?.takeIf { it.isNotBlank() }?.let { File(it) }
    ?: System.getenv("SENTRIX_APK")?.takeIf { it.isNotBlank() }?.let { File(it) }
val sentrixVersionProperty = providers.gradleProperty("sentrixRendererVersion").orNull
    ?: System.getProperty("sentrixRendererVersion")
    ?: System.getenv("SENTRIX_VERSION")
val sentrixSha256Property = providers.gradleProperty("sentrixRendererSha256").orNull
    ?: System.getProperty("sentrixRendererSha256")
    ?: System.getenv("SENTRIX_SHA256")

data class SentrixReleaseInfo(
    val tag: String,
    val version: String,
    val assetName: String,
    val url: String,
    val sha256: String
)

// Version aur APK naam root ki version.properties file se aate hain
val versionProps = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
fun versionProp(key: String): String =
    versionProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
        ?: error("version.properties me '$key' missing hai")

android {
    namespace = "com.tungsten.fcl"
    compileSdk = libs.versions.compileSdk.get().toInt()

    var localProperty: Properties? = null
    if (file("${rootDir}/local.properties").exists()) {
        localProperty = Properties()
        file("${rootDir}/local.properties").inputStream().use { localProperty.load(it) }
    }
    val pwd = System.getenv("FCL_KEYSTORE_PASSWORD") ?: localProperty?.getProperty("pwd")
    val curseApiKey = System.getenv("CURSE_API_KEY") ?: localProperty?.getProperty("curse.api.key")
    val oauthApiKey = System.getenv("OAUTH_API_KEY") ?: localProperty?.getProperty("oauth.api.key")
    // 命令行 -Darch 优先；local.properties 仅在命令行未指定时生效
    if (System.getProperty("arch") == null && localProperty != null && localProperty.getProperty(
            "arch",
            "all"
        ) == "arm64"
    )
        System.setProperty("arch", "arm64")

    signingConfigs {
        create("FCLKey") {
            storeFile = file("../key-store.jks")
            storePassword = pwd
            keyAlias = "FCL-Key"
            keyPassword = pwd
        }
        create("FCLDebugKey") {
            storeFile = file("../debug-key.jks")
            storePassword = "FCL-Debug"
            keyAlias = "FCL-Debug"
            keyPassword = "FCL-Debug"
        }
        // minSdk 26 ≥ 24，v1 已无必要，统一启用 v2 + v3 签名方案
        configureEach {
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    defaultConfig {
        applicationId = "com.afl.mc"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = versionProp("versionCode").toInt()
        versionName = versionProp("versionName")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        externalNativeBuild {
            cmake {
                arguments("-DANDROID_STL=c++_shared")
            }
        }
    }

    testBuildType = "fordebug"

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("FCLKey")
        }
        getByName("debug") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("FCLKey")
        }
        create("fordebug") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("FCLDebugKey")
            // Keep the FileProvider authority aligned with the debug application ID.
            resValue("string", "file_browser_provider", "com.afl.mc.debug.provider")
        }
        configureEach {
            resValue("string", "app_version", defaultConfig.versionName.toString())
            resValue("string", "curse_api_key", curseApiKey.toString())
            resValue("string", "oauth_api_key", oauthApiKey.toString())
        }
    }



    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // core library desugaring：java.time / java.util.stream / Optional 等脱糖到 minSdk 26 可用
        isCoreLibraryDesugaringEnabled = true
    }

    // Generated by fetchSentrixRenderer before preBuild. Keeping these files in
    // build/ prevents stale renderer binaries from entering source control.
    sourceSets.getByName("main").apply {
        jniLibs.srcDir(File(sentrixOutputDir, "jniLibs").absolutePath)
        assets.srcDir(File(sentrixOutputDir, "assets").absolutePath)
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += listOf("**/libbytehook.so")
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
        resValues = true
        prefab = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/jni/CMakeLists.txt")
        }
    }

    ndkVersion = "27.0.12077973"

    splits {
        val arch = System.getProperty("arch", "all")
        if (arch != "all") {
            abi {
                isEnable = true
                reset()
                when (arch) {
                    "arm" -> include("armeabi-v7a")
                    "arm64" -> include("arm64-v8a")
                    "x86" -> include("x86")
                    "x86_64" -> include("x86_64")
                }
            }
        }
    }
}

val fetchSentrixRenderer by tasks.registering {
    group = "build"
    description = "Resolve, download, verify, and extract the latest built-in Sentrix renderer."
    inputs.property("override", suppliedSentrixApk?.absolutePath ?: "")
    if (suppliedSentrixApk == null) outputs.file(sentrixCachedApk)
    else inputs.file(suppliedSentrixApk)
    outputs.dir(sentrixOutputDir)
    // Always check for a new release. A cached output must not pin the renderer forever.
    outputs.upToDateWhen { false }

    doLast {
        fun File.sha256Hex(): String {
            val digest = MessageDigest.getInstance("SHA-256")
            inputStream().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }

        fun normalizeSha256(value: String): String {
            val normalized = value.removePrefix("sha256:").lowercase()
            require(Regex("[0-9a-f]{64}").matches(normalized)) {
                "Invalid Sentrix SHA-256: $value"
            }
            return normalized
        }

        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build()

        fun request(url: String, accept: String, api: Boolean = false): HttpRequest.Builder {
            val builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(5))
                .header("Accept", accept)
                .header("User-Agent", "AstraForge-Launcher-renderer-fetch")
            if (api) {
                val token = System.getenv("GITHUB_TOKEN") ?: System.getenv("GH_TOKEN")
                if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
            }
            return builder.GET()
        }

        fun latestRelease(): SentrixReleaseInfo {
            val response = client.send(
                request(sentrixReleaseApiUrl, "application/vnd.github+json", api = true)
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .build(),
                HttpResponse.BodyHandlers.ofString()
            )
            require(response.statusCode() == 200) {
                "Could not resolve the latest Sentrix release (HTTP ${response.statusCode()}). " +
                    "The build will not use a stale or unverified renderer."
            }
            val release = JsonSlurper().parseText(response.body()) as? Map<*, *>
                ?: error("GitHub returned invalid Sentrix release metadata")
            require(release["draft"] != true && release["prerelease"] != true) {
                "The latest Sentrix release is not a stable release"
            }
            val tag = release["tag_name"] as? String
                ?: error("The latest Sentrix release has no tag_name")
            val tagVersion = tag.removePrefix("V").removePrefix("v")
            val assets = (release["assets"] as? List<*>)
                .orEmpty()
                .mapNotNull { it as? Map<*, *> }
                .filter { (it["name"] as? String)?.endsWith(".apk") == true }
            val expectedName = "Sentrix-$tagVersion.apk"
            val asset = assets.firstOrNull { it["name"] == expectedName }
                ?: assets.singleOrNull()
                ?: error("Could not identify one universal Sentrix APK in release $tag; expected $expectedName")
            val assetName = asset["name"] as? String
                ?: error("The latest Sentrix release asset has no name")
            val version = assetName.removePrefix("Sentrix-").removeSuffix(".apk")
            require(version.isNotBlank() && Regex("[A-Za-z0-9._-]+").matches(version)) {
                "Invalid Sentrix version in asset $assetName"
            }
            val url = asset["browser_download_url"] as? String
                ?: error("The latest Sentrix release asset has no download URL")
            val uri = URI.create(url)
            require(uri.scheme == "https" && uri.host == "github.com") {
                "Refusing a non-GitHub Sentrix download URL: $url"
            }
            val digest = asset["digest"] as? String
                ?: error("Sentrix $tag has no SHA-256 digest; refusing to bundle an unverified APK")
            require(digest.startsWith("sha256:")) {
                "Sentrix $tag has an unsupported asset digest; expected sha256"
            }
            return SentrixReleaseInfo(tag, version, assetName, url, normalizeSha256(digest))
        }

        val overrideVersion = sentrixVersionProperty?.takeIf { it.isNotBlank() }
        val overrideSha256 = sentrixSha256Property?.takeIf { it.isNotBlank() }
        require(overrideVersion == null || overrideSha256 != null) {
            "Provide both -PsentrixRendererVersion and -PsentrixRendererSha256 for an offline renderer"
        }
        require(overrideSha256 == null || overrideVersion != null) {
            "Provide both -PsentrixRendererVersion and -PsentrixRendererSha256 for an offline renderer"
        }
        val release = if (suppliedSentrixApk != null && overrideVersion != null && overrideSha256 != null) {
            require(Regex("[A-Za-z0-9._-]+").matches(overrideVersion)) {
                "Invalid offline Sentrix version: $overrideVersion"
            }
            SentrixReleaseInfo(
                tag = "local",
                version = overrideVersion,
                assetName = suppliedSentrixApk.name,
                url = "local",
                sha256 = normalizeSha256(overrideSha256)
            )
        } else {
            latestRelease()
        }

        val apkFile = suppliedSentrixApk ?: sentrixCachedApk
        if (suppliedSentrixApk == null &&
            (!apkFile.isFile || apkFile.sha256Hex() != release.sha256)
        ) {
            apkFile.parentFile.mkdirs()
            val partialApk = File(apkFile.path + ".part")
            partialApk.delete()
            val response = client.send(
                request(release.url, "application/octet-stream").build(),
                HttpResponse.BodyHandlers.ofFile(partialApk.toPath())
            )
            if (response.statusCode() !in 200..299) {
                partialApk.delete()
                error("Sentrix download failed with HTTP ${response.statusCode()}: ${release.url}")
            }
            if (partialApk.sha256Hex() != release.sha256) {
                partialApk.delete()
                error("Sentrix SHA-256 mismatch for ${release.version}; refusing to package the downloaded renderer")
            }
            Files.move(partialApk.toPath(), apkFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }

        require(apkFile.isFile) {
            "Sentrix APK not found: ${apkFile.absolutePath}. Provide it with -PsentrixApk or SENTRIX_APK."
        }
        val actualSha256 = apkFile.sha256Hex()
        require(actualSha256.equals(release.sha256, ignoreCase = true)) {
            "Sentrix APK checksum mismatch for ${release.version}: expected ${release.sha256}, got $actualSha256. " +
                "Provide the matching APK and metadata with -PsentrixApk, -PsentrixRendererVersion and -PsentrixRendererSha256."
        }

        sentrixOutputDir.deleteRecursively()
        val abis = listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        val libraries = listOf("libsentrix.so", "libsentrix_legacy.so")
        val licenses = listOf("Sentrix-LICENSE.txt", "gl4es-LICENSE.txt")
        ZipFile(apkFile).use { zip ->
            fun extract(entryName: String, target: File) {
                val entry = zip.getEntry(entryName)
                    ?: error("Sentrix APK is missing required entry: $entryName")
                require(!entry.isDirectory && entry.size > 0) { "Empty Sentrix entry: $entryName" }
                target.parentFile.mkdirs()
                zip.getInputStream(entry).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }

            abis.forEach { abi ->
                libraries.forEach { library ->
                    extract("lib/$abi/$library", File(sentrixOutputDir, "jniLibs/$abi/$library"))
                }
            }
            licenses.forEach { license ->
                extract(
                    "assets/licenses/$license",
                    File(sentrixOutputDir, "assets/licenses/$license")
                )
            }
        }
        val sourceUrl = if (suppliedSentrixApk == null) release.url else "local"
        File(sentrixOutputDir, "renderer.properties").writeText(
            "version=${release.version}\n" +
                "releaseTag=${release.tag}\n" +
                "releaseAsset=${release.assetName}\n" +
                "sourceApkSha256=$actualSha256\n" +
                "sourceApkUrl=$sourceUrl\n" +
                "sourceApkName=${apkFile.name}\n"
        )
    }
}

tasks.named("preBuild") { dependsOn(fetchSentrixRenderer) }
tasks.matching {
    it.name.startsWith("merge") &&
        (it.name.contains("JniLibs") || it.name.contains("Assets"))
}.configureEach { dependsOn(fetchSentrixRenderer) }

/**
 * 按 -Darch 过滤 JRE 压缩包，生成当前架构需要的资产目录。
 * 非 all 构建只保留 version、universal 和 bin-<arch>.tar.xz（运行时两者都需要，见 RuntimeUtils#installJava）。
 */
abstract class FilterJreAssets : Sync() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty
}

val filterJreAssets = tasks.register<FilterJreAssets>("filterJreAssets") {
    val arch = System.getProperty("arch", "all")
    // Copy/Sync 的 up-to-date 检查不包含 copy spec 的过滤规则，必须显式声明 arch 输入，
    // 否则切换架构时任务不会重跑，产物会残留上一架构的 JRE 包
    inputs.property("arch", arch)
    from(layout.projectDirectory.dir("src/main/jreAssets"))
    into(outputDir)
    if (arch != "all") {
        exclude { it.name.startsWith("bin-") && it.name != "bin-$arch.tar.xz" }
    }
}

/**
 * 为 assets/game 下随启动解包的内置 jar 生成同名 .sha1 校验文件（内容为小写十六进制哈希），
 * 运行时与本地已释放文件比对，一致则跳过重复解包。
 * 产物位于 src/main/assets 源目录内，故不声明输入输出——声明输出会让 lintVitalAnalyze 等隐式消费方
 * 触发 Gradle 依赖校验错误；无输出任务每次构建都执行，内容不变时不落盘。
 */
val updateBuiltinJarSha1 = tasks.register("updateBuiltinJarSha1") {
    val gameAssetsDir = layout.projectDirectory.dir("src/main/assets/game")
    val builtinJars = listOf("MioLibPatcher.jar", "MioLaunchWrapper.jar")
    doLast {
        builtinJars.forEach { name ->
            val sha1File = gameAssetsDir.file("$name.sha1").asFile
            val sha1 = HexFormat.of()
                .formatHex(MessageDigest.getInstance("SHA-1").digest(gameAssetsDir.file(name).asFile.readBytes()))
            if (sha1File.takeIf { it.isFile }?.readText() != sha1) sha1File.writeText(sha1)
        }
    }
}

// 内置 jar 更新后自动续期 .sha1，避免包内校验值过期导致比对恒不一致、每次启动都重复解包
tasks.matching { it.name.matches(Regex("merge.*Assets")) }.configureEach {
    dependsOn(updateBuiltinJarSha1)
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            if (output is com.android.build.api.variant.impl.VariantOutputImpl) {
                (output.getFilter(ABI)?.identifier ?: "all").let { abi ->
                    output.outputFileName =
                        "${versionProp("apkName")}-${project.android.defaultConfig.versionName}-${abi}.apk"
                }
            }
        }

        // JRE 资产不放在 src/main/assets 里（AGP 的 mergeAssets 不应用 source set 的 exclude 过滤），
        // 而是按架构注册为生成源；arch 变化会让 Sync 任务重新执行，mergeAssets 随之重跑，避免产物残留旧架构文件。
        if (System.getProperty("arch", "all") != "all") {
            variant.sources.assets?.addGeneratedSourceDirectory(filterJreAssets) { it.outputDir }
        } else {
            variant.sources.assets?.addStaticSourceDirectory("src/main/jreAssets")
        }

        // LWJGL natives 打包在 lwjgl-*-natives aar 的 assets/app_runtime/lwjgl/<版本>/natives/<abi> 下，
        // JNA natives 在 assets/app_runtime/jna/<版本>/natives/<abi> 下，
        // 均不走 AGP 的 abiFilters，需在 mergeAssets 后手动按架构删除其他 ABI 的 natives 目录。
        val variantName = variant.name.replaceFirstChar { it.uppercaseChar() }
        afterEvaluate {
            val mergeAssets =
                tasks.named("merge${variantName}Assets", MergeSourceSetFolders::class.java)
            val arch = System.getProperty("arch", "all")
            // 显式声明 arch 输入，arch 变化时任务重跑，避免产物残留上一架构的 natives
            mergeAssets.configure { inputs.property("lwjglArch", arch) }
            mergeAssets.configure {
                doLast {
                    if (arch == "all") return@doLast
                    val abi = when (arch) {
                        "arm" -> "armeabi-v7a"
                        "arm64" -> "arm64-v8a"
                        "x86" -> "x86"
                        "x86_64" -> "x86_64"
                        else -> return@doLast
                    }
                    val assetsDir = outputDir.get().asFile
                    // 版本列表从 libs 下的 lwjgl-*-natives-release.aar 文件名推导，避免新增版本时忘记同步
                    val lwjglVersions = project.file("libs").listFiles { f ->
                        f.name.matches(Regex("lwjgl-\\d+\\.\\d+\\.\\d+-natives-release\\.aar"))
                    }
                        ?.map { Regex("lwjgl-(\\d+\\.\\d+\\.\\d+)-natives-release\\.aar").find(it.name)!!.groupValues[1] }
                        ?: emptyList()
                    lwjglVersions.forEach { version ->
                        val nativesDir = File(assetsDir, "app_runtime/lwjgl/$version/natives")
                        if (nativesDir.isDirectory) {
                            nativesDir.listFiles()?.forEach { dir ->
                                if (dir.isDirectory && dir.name != abi) {
                                    logger.lifecycle("删除非目标架构 natives: $dir")
                                    dir.deleteRecursively()
                                }
                            }
                        }
                    }
                    // JNA natives 在 assets/app_runtime/jna/<版本>/natives/<abi> 下，同样按架构裁剪
                    File(assetsDir, "app_runtime/jna").listFiles()?.forEach { versionDir ->
                        val nativesDir = File(versionDir, "natives")
                        if (nativesDir.isDirectory) {
                            nativesDir.listFiles()?.forEach { dir ->
                                if (dir.isDirectory && dir.name != abi) {
                                    logger.lifecycle("删除非目标架构 natives: $dir")
                                    dir.deleteRecursively()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// Room schema 导出（收藏库用，为将来迁移留底）
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))
    implementation(project(":ZipFileSystem"))
    implementation(project(":PetLib"))
    implementation(project(":Terracotta"))
    implementation(libs.commons.io)
    implementation(libs.jelf)
    implementation(libs.nanohttpd)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.opennbt)
    implementation(libs.lz4)
    implementation(libs.gson)
    implementation(libs.tomlj)
    implementation(libs.constant.pool.scanner)
    implementation(libs.jsoup)
    implementation(libs.chardet)
    implementation(libs.junrar)
    implementation(libs.bytehook)
    implementation(libs.appcompat)
    implementation(libs.androidx.viewpager2)
    implementation(libs.core.splashscreen)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.recyclerview)
    implementation(libs.coroutines.android)
    implementation(libs.glide)
    implementation(libs.touchcontroller)
    implementation(libs.palette.ktx)
    implementation(libs.gamepad.remapper)
    implementation(libs.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
}

tasks.register("updateMap") {
    doLast {
        val list = mutableListOf<String>()
        val mapFile = file("${rootDir}/version_map.json")
        mapFile.forEachLine {
            list.add(
                when {
                    it.contains("versionCode") -> it.replace(
                        Regex("[0-9]+"),
                        android.defaultConfig.versionCode.toString()
                    )

                    it.contains("versionName") -> it.replace(
                        Regex("\\d+(\\.\\d+)+"),
                        android.defaultConfig.versionName.toString()
                    )

                    it.contains("date") -> it.replace(
                        Regex("\\d{4}\\.\\d{2}\\.\\d{2}"),
                        SimpleDateFormat("yyyy.MM.dd").format(Date())
                    )

                    it.contains("url") -> it.replace(
                        Regex("\\d+(\\.\\d+)+"),
                        android.defaultConfig.versionName.toString()
                    )

                    else -> it
                }
            )
        }
        mapFile.writeText(list.joinToString("\n"), Charsets.UTF_8)
    }
}