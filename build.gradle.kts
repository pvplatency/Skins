import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    id("java")
    id("net.fabricmc.fabric-loom")
}

val mcVersion = property("minecraft_version").toString()
val modId = property("mod_id").toString()
val modVersion = property("version").toString()
val javaVersion = property("java_version").toString().toInt()
val loaderVersion = property("fabric_loader_version").toString()
val yaclVersion = property("yacl_version").toString()
val legacyPauseScreenAccessor = stonecutter.eval(stonecutter.current.version, "<26.4")

version = "${modVersion}+${mcVersion}-fabric"
group = property("group").toString()

base {
    archivesName.set(modId)
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") { name = "Fabric" }
    maven("https://maven.isxander.dev/releases") { name = "Xander Releases" }
    maven("https://maven.terraformersmc.com/releases/") { name = "Terraformers" }
    maven("https://api.modrinth.com/maven") { name = "Modrinth" }
}

dependencies {
    minecraft("com.mojang:minecraft:${mcVersion}")
    implementation("net.fabricmc:fabric-loader:${loaderVersion}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

    implementation("maven.modrinth:yacl:${yaclVersion}")
    include("maven.modrinth:yacl:${yaclVersion}")

    implementation("maven.modrinth:modmenu:${property("modmenu_version")}")

    compileOnly("maven.modrinth:capes:${property("capes_version")}")
    compileOnly("maven.modrinth:minecraftcapes:${property("minecraftcapes_version")}")
    compileOnly("maven.modrinth:entitytexturefeatures:${property("etf_version")}")
    compileOnly("maven.modrinth:entity-model-features:${property("emf_version")}")
    compileOnly("maven.modrinth:fancymenu:${property("fancymenu_version")}")
    compileOnly("maven.modrinth:wavey-capes:${property("waveycapes_version")}")

    implementation("com.konghq:unirest-java:${property("unirest_version")}:standalone")
    include("com.konghq:unirest-java:${property("unirest_version")}:standalone")
    implementation("org.jsoup:jsoup:${property("jsoup_version")}")
    include("org.jsoup:jsoup:${property("jsoup_version")}")
    implementation("commons-validator:commons-validator:${property("commons_validator_version")}")
    include("commons-validator:commons-validator:${property("commons_validator_version")}")
    implementation("com.drewnoakes:metadata-extractor:${property("metadata_extractor_version")}")
    include("com.drewnoakes:metadata-extractor:${property("metadata_extractor_version")}")
}

extensions.configure<LoomGradleExtensionAPI>("loom") {
    val ct = rootProject.file("src/main/resources/${modId}.classtweaker")
    if (ct.exists()) {
        accessWidenerPath.set(ct)
    }
}

stonecutter {
    replacements.string {
        direction = stonecutter.eval(stonecutter.current.version, ">=26.4")
        replace("net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.gui.GuiPipeline")
        replace("RenderPipelines.GUI_TEXTURED", "GuiPipeline.TEXTURED")
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("mod_version", modVersion)
    inputs.property("target_loader", loaderVersion)
    inputs.property("target_minecraft", mcVersion)
    inputs.property("target_yacl", "*")
    inputs.property("legacyPauseScreenAccessor", legacyPauseScreenAccessor)

    filesMatching("fabric.mod.json") {
        expand(
            "mod_version" to modVersion,
            "target_loader" to loaderVersion,
            "target_minecraft" to mcVersion,
            "target_yacl" to "*"
        )
    }

    filesMatching("skins.mixins.json") {
        filter { line ->
            if (!legacyPauseScreenAccessor && line.trim() == "\"accessor.GameMenuScreenAccessor\",") "" else line
        }
    }
}
