plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(11)
}

dependencies {
    implementation(project(":engine-api"))
    testImplementation(libs.junit)
}
