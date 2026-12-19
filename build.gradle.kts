import net.legacyfabric.legacylooming.LegacyUtilsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    // Applies the correct loom variant for the current Minecraft version:
    // fabric-loom (unobfuscated) for 26.1+, fabric-loom-remap for older versions.
    id("dev.kikugie.loom-back-compat")

    // Kotlin is used on modern versions only; applied conditionally below.
    id("org.jetbrains.kotlin.jvm") version "2.5.0" apply false

    // Legacy Fabric tooling for 1.8.9. Applies fabric-loom-remap and provides
    // Legacy Yarn mappings plus the Legacy Fabric Maven repository.
    // Keep this version in sync with `loomx.loom_version` for 1.8.9
    // in stonecutter.properties.toml.
    id("legacy-looming") version "1.16-SNAPSHOT" apply false
}

// 1.8.9 is built with Legacy Fabric, Legacy Yarn mappings and Java 8, without Kotlin.
// 1.21.11 and 26.3 are built with Mojang mappings, Kotlin and Java 21/25.
val isLegacy = sc.current.parsed < "1.21"

if (isLegacy) {
    apply(plugin = "legacy-looming")
} else {
    apply(plugin = "org.jetbrains.kotlin.jvm")
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = sc.properties["mod.id"]

val javaVersion: Int = when {
    sc.current.parsed >= "26.1" -> 25
    sc.current.parsed >= "1.20.5" -> 21
    else -> 8
}
val requiredJava: JavaVersion = when (javaVersion) {
    8 -> JavaVersion.VERSION_1_8
    21 -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_25
}

// Extra fabric.mod.json dependency entry for fabric-language-kotlin (modern versions only)
val fabricLanguageKotlinDep = if (isLegacy) "" else {
    val flkVersion = sc.properties["deps.fabric_language_kotlin"]
    ",\n    \"fabric-language-kotlin\": \">=${flkVersion.substringBefore('+')}\""
}

repositories {
    /**
     * Loom and legacy-looming add the Minecraft, Fabric and Legacy Fabric
     * repositories. mavenCentral is needed for the Kotlin standard library.
     */
    mavenCentral()
    // Discord Rich Presence bindings and native libraries are built by
    // JitPack directly from GitHub (the original jcenter artifacts are gone).
    maven("https://jitpack.io")
}

// Discord Rich Presence libraries (see src/main/java/dev/radion/client/rpc/DiscordRpc.java).
// A dedicated configuration is used because the jars serve two purposes:
// they are compiled against AND merged into the mod jar below. They cannot
// simply be nested with `include`: fabric-loader silently ignores nested
// jars that do not contain a fabric.mod.json (ModDiscoverer.computeJarStream
// returns null for them), so plain library jars would never reach the
// runtime classpath.
val rpcLibs = configurations.create("rpcLibs")

// Puts the libraries on the compile classpath (DiscordRpc.java) and on the
// dev runtime classpath (runClient). In production the classes come from the
// merged copy inside the mod jar instead.
configurations.named("implementation") { extendsFrom(rpcLibs) }

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")

    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")

    // Discord RPC: JNA bindings + native discord-rpc binaries + a modern JNA.
    rpcLibs("com.github.MinnDevelopment:java-discord-rpc:v2.0.1") {
        // Its POM depends on club.minnced:discord-rpc-release, which only ever
        // existed on the dead jcenter repository. The same natives are
        // re-published on JitPack as com.github.MinnDevelopment (below).
        exclude(group = "club.minnced", module = "discord-rpc-release")
    }
    rpcLibs("com.github.MinnDevelopment:discord-rpc-release:v3.3.0")
    // The bindings pull in JNA 4.4.0, which does not run on Java 21/25.
    // 5.19.1 is compiled for Java 8, so one version works on all targets.
    rpcLibs("net.java.dev.jna:jna:5.19.1")

    if (isLegacy) {
        // Legacy Yarn mappings for 1.8.9 (build number in stonecutter.properties.toml)
        // NB: must be `project.extensions` - a bare `extensions` inside `dependencies {}`
        // resolves to the DependencyHandler's extension container, not the project's.
        mappings(
            project.extensions.getByType<LegacyUtilsExtension>()
                .yarn(sc.current.version, sc.properties["deps.yarn_build"].toInt())
        )
        // Legacy Fabric API: https://legacyfabric.net/usage.html
        modImplementation(
            "net.legacyfabric.legacy-fabric-api:legacy-fabric-api:${sc.properties["deps.fabric_api"]}"
        )
    } else {
        // Applies official Mojang mappings on obfuscated versions; a no-op on 26.1+
        loomx.applyMojangMappings()
        modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
        // Kotlin standard library at runtime for the Kotlin entrypoint
        modImplementation("net.fabricmc:fabric-language-kotlin:${sc.properties["deps.fabric_language_kotlin"]}")
    }
}

if (!isLegacy) {
    // Only the Kotlin entrypoint is compiled on modern versions;
    // the Java entrypoint in src/main/java is for 1.8.9 only.
    sourceSets.named("main") {
        java.exclude("dev/radion/client/RadionClient.java")
    }

    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.fromTarget(javaVersion.toString()))
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(javaVersion)
    }
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, value: String) {
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", sc.properties["mod.id"])
            register("name", sc.properties["mod.name"])
            register("version", sc.properties["mod.version"])
            register("minecraft", sc.properties["mod.mc_compat"])
            register(
                "loader",
                Regex("\\d+\\.\\d+(?:\\.\\d+)?").find(sc.properties["deps.fabric_loader"])!!.value
            )
            register("flk", fabricLanguageKotlinDep)
        }

        filesMatching("fabric.mod.json") { expand(props) }
    }

    // Includes the license file in the built mod jar
    named<Jar>("jar") {
        val modId = sc.properties["mod.id"]
        inputs.property("mod_id", modId)
        from(rootProject.file("LICENSE")) { rename { "$it-$modId" } }

        // Merge the Discord RPC libraries into the mod jar (see rpcLibs above).
        // The mod jar is the only classpath entry at runtime, so this is what
        // makes club.minnced / com.sun.jna classes and the native binaries
        // (win32-x86-64/discord-rpc.dll, ...) available to DiscordRpc.java.
        inputs.files(rpcLibs)
        from(provider { rpcLibs.map { zipTree(it) } }) {
            exclude("META-INF/MANIFEST.MF")
            exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
            exclude("module-info.class")
        }
        // The three jars may carry duplicate metadata entries; keep the first.
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to build/libs/${sc.properties["mod.version"]}/"

        inputs.property("version", sc.properties["mod.version"])
        // loomx.mod(Sources)Jar returns the jar task for the applied loom variant
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}
