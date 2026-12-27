import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

plugins {
    java
    kotlin("jvm") version "2.3.10"
    kotlin("plugin.lombok") version "2.3.10"
}

group = "dev.mcp"
version = "1.8.9"
description = "MCP for 1.8.9"

val lwjglVersion = providers.gradleProperty("lwjglVersion").get()
val jinputVersion = providers.gradleProperty("jinputVersion").get()
val lombokVersion = providers.gradleProperty("lombokVersion").get()

val osNameLower = System.getProperty("os.name").lowercase()
val currentNativeClassifier = when {
    osNameLower.contains("win") -> "natives-windows"
    osNameLower.contains("mac") || osNameLower.contains("darwin") -> "natives-osx"
    else -> "natives-linux"
}

kotlin {
    jvmToolchain(8)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

repositories {
    mavenCentral()
    maven("https://libraries.minecraft.net/")
    maven("https://jitpack.io")
    maven("https://repo.marcloud.net/")
    maven("https://litarvan.github.io/maven")
}

val pinned = listOf(
    "io.netty:netty-all:4.0.25.Final",
    "com.mojang:patchy:1.7.7",
    "net.sf.jopt-simple:jopt-simple:4.6",
    "net.java.jinput:jinput:$jinputVersion",
    "com.mojang:icu4j-core-mojang:51.2",
    "org.apache.httpcomponents:httpclient:4.5.13",
    "org.apache.httpcomponents:httpcore:4.3.2",
    "com.github.oshi:oshi-core:6.4.5",
    "net.java.dev.jna:jna:3.4.0",
    "net.java.dev.jna:platform:3.4.0",
    "net.java.jutils:jutils:1.0.0",
    "commons-logging:commons-logging:1.1.3",
    "org.apache.commons:commons-compress:1.21",
    "org.apache.logging.log4j:log4j-api:2.17.1",
    "org.apache.logging.log4j:log4j-core:2.17.1",
    "tv.twitch:twitch:6.5",
    "com.google.guava:guava:20.0",
    "com.mojang:realms:1.8.19",
    "org.apache.commons:commons-lang3:3.3.2",
    "commons-io:commons-io:2.4",
    "commons-codec:commons-codec:1.9",
    "com.google.code.gson:gson:2.10.1",
    "com.paulscode.sound:libraryjavasound:20101123",
    "com.paulscode.sound:codecwav:20101023",
    "com.paulscode.sound:soundsystem:20120107",
    "com.paulscode.sound:codecjorbis:20101023",
    "com.paulscode.sound:librarylwjglopenal:20100824",
    "com.mojang:authlib:1.5.21",
)

val lwjglDeps = listOf(
    "org.lwjgl.lwjgl:lwjgl:$lwjglVersion",
    "org.lwjgl.lwjgl:lwjgl_util:$lwjglVersion",
)

val nativesConfig by configurations.creating {
    isTransitive = false
    isCanBeConsumed = false
    isCanBeResolved = true
}

val allNativesConfig by configurations.creating {
    isTransitive = false
    isCanBeConsumed = false
    isCanBeResolved = true
}

val nativePlatforms = listOf(
    "org.lwjgl.lwjgl:lwjgl-platform:$lwjglVersion",
    "net.java.jinput:jinput-platform:$jinputVersion",
)

val exportNativeClassifiers = listOf("natives-windows", "natives-linux")

dependencies {
    pinned.forEach { implementation(it) }
    lwjglDeps.forEach { implementation(it) }

    nativePlatforms.forEach { coord ->
        add(nativesConfig.name, "$coord:$currentNativeClassifier")
        exportNativeClassifiers.forEach { classifier ->
            add(allNativesConfig.name, "$coord:$classifier")
        }
    }

    compileOnly("org.projectlombok:lombok:$lombokVersion")
    annotationProcessor("org.projectlombok:lombok:$lombokVersion")
    testCompileOnly("org.projectlombok:lombok:$lombokVersion")
    testAnnotationProcessor("org.projectlombok:lombok:$lombokVersion")

    testImplementation(kotlin("test"))
}

listOf("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath").forEach { name ->
    configurations.named(name) {
        resolutionStrategy.force(*(pinned + lwjglDeps).toTypedArray())
    }
}

sourceSets {
    main {
        java.srcDir("src/main/java")
        kotlin.srcDir("src/main/java")
    }
}

// ---------------------------------------------------------------------------
// Extraer los nativos del OS actual a build/natives/<classifier>
// ---------------------------------------------------------------------------
val nativesDir = layout.buildDirectory.dir("natives/$currentNativeClassifier")

val extractNatives = tasks.register<Sync>("extractNatives") {
    group = "build"
    description = "Extrae las librerias nativas de LWJGL y JInput (.dll / .so / .dylib) para el OS actual"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(nativesConfig.elements.map { files -> files.map { zipTree(it.asFile) } })
    exclude("META-INF/**")
    into(nativesDir)
}

// ---------------------------------------------------------------------------
// Ejecutar el cliente:  gradle runClient
// ---------------------------------------------------------------------------
tasks.register<JavaExec>("runClient") {
    group = "application"
    description = "Lanza MCP (Start) con test_run como carpeta del juego"
    dependsOn(extractNatives)

    val gameDirName = providers.gradleProperty("mcp.gameDir").orElse("test_run").get()
    val assetsDirProp = providers.gradleProperty("mcp.assetsDir").orElse("").get()
    val assetIndexProp = providers.gradleProperty("mcp.assetIndex").orElse("1.8").get()
    val extraArgs = providers.gradleProperty("clientArgs").orElse("").get()
    val extractedNativesPath = nativesDir.get().asFile.absolutePath

    mainClass.set("Start")
    classpath = sourceSets.main.get().runtimeClasspath
    workingDir = file(gameDirName)
    standardInput = System.`in`

    systemProperty("java.net.preferIPv4Stack", "true")
    systemProperty("java.library.path", extractedNativesPath)
    systemProperty("org.lwjgl.librarypath", extractedNativesPath)
    systemProperty("net.java.games.input.librarypath", extractedNativesPath)

    systemProperty("mcp.assetIndex", assetIndexProp)
    if (assetsDirProp.isNotBlank()) {
        systemProperty("mcp.assetsDir", file(assetsDirProp).absolutePath)
    }
    if (osNameLower.contains("mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
    if (extraArgs.isNotBlank()) {
        args(extraArgs.trim().split(Regex("\\s+")))
    }

    doFirst { workingDir.mkdirs() }
}

// ---------------------------------------------------------------------------
// Jar con todas las dependencias
// ---------------------------------------------------------------------------
val fatJar = tasks.register<Jar>("fatJar") {
    group = "build"
    description = "Jar con todas las dependencias (jar-with-dependencies)"
    archiveClassifier.set("jar-with-dependencies")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    isZip64 = true

    from(sourceSets.main.get().output)
    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith(".jar") }
            .map { zipTree(it) }
    })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}

// ---------------------------------------------------------------------------
// Genera el .json de la version a partir de lo que Gradle realmente resolvio.
// ---------------------------------------------------------------------------
tasks.register("buildVersion") {
    group = "build"
    description = "Genera build/version/<id>/ con el jar sin dependencias y el .json de la version"
    dependsOn(tasks.jar)
    notCompatibleWithConfigurationCache("Resuelve las librerias y consulta repositorios en doLast")

    val runtimeArtifacts = configurations.runtimeClasspath.get().incoming.artifacts
    val nativeArtifacts = allNativesConfig.incoming.artifacts
    val templateFile = layout.projectDirectory.file("version-template.json").asFile
    val outDir = layout.buildDirectory.dir("version")
    val jarFile = tasks.jar.flatMap { it.archiveFile }

    doLast {
        val repos = listOf(
            "https://libraries.minecraft.net/",
            "https://repo1.maven.org/maven2/",
            "https://repo.marcloud.net/",
            "https://jitpack.io/",
            "https://litarvan.github.io/maven/",
        )

        fun sha1Of(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-1")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }

        fun existsWithSize(url: String, size: Long): Boolean = try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = "HEAD"
            c.connectTimeout = 8000
            c.readTimeout = 20000
            c.instanceFollowRedirects = true
            val ok = c.responseCode == 200
            val len = c.contentLengthLong
            c.disconnect()
            ok && (len < 0 || len == size)
        } catch (e: Exception) {
            false
        }

        @Suppress("UNCHECKED_CAST")
        val template = groovy.json.JsonSlurper().parseText(templateFile.readText()) as Map<String, Any?>
        val id = template["id"] as String

        val libs = ArrayList<Map<String, Any?>>()
        val missing = ArrayList<String>()

        runtimeArtifacts.artifacts.forEach { art ->
            val cid = art.id.componentIdentifier as? ModuleComponentIdentifier
                ?: return@forEach
            val file = art.file
            val name = "${cid.group}:${cid.module}:${cid.version}"
            val path = "${cid.group.replace('.', '/')}/${cid.module}/${cid.version}/${file.name}"

            val url = repos.map { it + path }.firstOrNull { existsWithSize(it, file.length()) }
            if (url == null) {
                missing += name
                return@forEach
            }

            val entry = LinkedHashMap<String, Any?>()
            entry["name"] = name
            entry["downloads"] = mapOf(
                "artifact" to linkedMapOf<String, Any?>(
                    "path" to path,
                    "url" to url,
                    "sha1" to sha1Of(file.readBytes()),
                    "size" to file.length(),
                )
            )
            libs += entry
        }

        val groupedNatives = LinkedHashMap<String, LinkedHashMap<String, Any?>>()
        nativeArtifacts.artifacts.forEach { art ->
            val cid = art.id.componentIdentifier as? ModuleComponentIdentifier
                ?: return@forEach
            val file = art.file
            val classifier = file.name
                .removePrefix("${cid.module}-${cid.version}")
                .removeSuffix(".jar")
                .removePrefix("-")
            val osKey = when {
                classifier.startsWith("natives-windows") -> "windows"
                classifier.startsWith("natives-linux") -> "linux"
                classifier.startsWith("natives-osx") || classifier.startsWith("natives-macos") -> "osx"
                else -> return@forEach
            }
            val baseCoord = "${cid.group}:${cid.module}:${cid.version}"
            val path = "${cid.group.replace('.', '/')}/${cid.module}/${cid.version}/${file.name}"
            val url = repos.map { it + path }.firstOrNull { existsWithSize(it, file.length()) }
            if (url == null) {
                missing += "$baseCoord:$classifier"
                return@forEach
            }

            val entry = groupedNatives.getOrPut(baseCoord) {
                linkedMapOf(
                    "name" to baseCoord,
                    "natives" to LinkedHashMap<String, String>(),
                    "extract" to mapOf("exclude" to listOf("META-INF/")),
                    "downloads" to linkedMapOf("classifiers" to LinkedHashMap<String, Any?>()),
                )
            }

            @Suppress("UNCHECKED_CAST")
            (entry["natives"] as MutableMap<String, String>)[osKey] = classifier
            @Suppress("UNCHECKED_CAST")
            val downloads = entry["downloads"] as MutableMap<String, Any?>
            @Suppress("UNCHECKED_CAST")
            (downloads["classifiers"] as MutableMap<String, Any?>)[classifier] = linkedMapOf<String, Any?>(
                "path" to path,
                "url" to url,
                "sha1" to sha1Of(file.readBytes()),
                "size" to file.length(),
            )
        }
        libs.addAll(groupedNatives.values)

        if (missing.isNotEmpty()) {
            throw GradleException(
                "No se encontraron estas librerías en ningún repositorio (o con distinto tamaño):\n  " +
                    missing.joinToString("\n  ")
            )
        }

        val out = LinkedHashMap<String, Any?>()
        val time = OffsetDateTime.now(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx"))

        template.forEach { (k, v) ->
            out[k] = if (k == "time" || k == "releaseTime") time else v
            if (k == "minecraftArguments") out["libraries"] = libs
        }
        if (!out.containsKey("libraries")) out["libraries"] = libs

        val dir = outDir.get().dir(id).asFile
        dir.mkdirs()
        File(dir, "$id.json").writeText(
            groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(out)) + "\n"
        )
        jarFile.get().asFile.copyTo(File(dir, "$id.jar"), overwrite = true)

        println("Versión lista en: ${dir.absolutePath}  (${libs.size} librerías)")
    }
}
