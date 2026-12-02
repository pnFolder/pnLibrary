plugins {
    `java-library`
    `maven-publish`
}

base { archivesName = "${rootProject.property("pnlibrary.name")}-spi" }

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}

dependencies {
    api(project(":modules:api"))
    compileOnly(libs.jetbrains.annotations)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

