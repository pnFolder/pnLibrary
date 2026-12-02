// pnlibrary-bungee — BungeeCord / Waterfall adapter, JVM 8 bytecode

plugins {
    `java-library`
}

base { archivesName = "${rootProject.property("pnlibrary.name")}-bungee" }

dependencies {
    implementation(project(":modules:api"))
    implementation(project(":modules:spi"))
    implementation(project(":modules:core"))
    implementation(project(":platforms:bungee:api"))
    implementation(project(":platforms:loader"))
    implementation(libs.libby.bungee)
    implementation(libs.faststats.bungeecord.j8)
    implementation(libs.adventure.legacy)
    implementation(libs.adventure.platform.bungee)
    compileOnly(libs.bungeecord.api)
    compileOnly(libs.jetbrains.annotations)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.core)
    testImplementation(libs.bungeecord.api)
    testRuntimeOnly(libs.junit.launcher)
}

java {
    withSourcesJar()
}

val identityProperties = mapOf(
    "version" to version.toString(),
    "name" to rootProject.property("pnlibrary.name").toString(),
    "description" to rootProject.property("pnlibrary.description").toString(),
    "author" to rootProject.property("pnlibrary.authors").toString()
        .split(",").map(String::trim).filter(String::isNotEmpty).joinToString(", "),
)
tasks.named<ProcessResources>("processResources") {
    inputs.properties(identityProperties)
    filesMatching("bungee.yml") {
        expand(identityProperties)
    }
}
