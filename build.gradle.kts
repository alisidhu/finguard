// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.spotless)
}

val publishedModules =
    setOf(
        "finguard-core",
        "finguard-crypto",
        "finguard-storage",
        "finguard-network",
        "finguard-auth",
        "finguard-device",
        "finguard-logging",
    )

subprojects {
    group = "com.github.alisidhu.finguard"
    version = "1.0.0"

    if (name in publishedModules) {
        apply(plugin = "maven-publish")

        plugins.withId("com.android.library") {
            extensions.configure<com.android.build.api.dsl.LibraryExtension> {
                publishing {
                    singleVariant("release") {
                        withSourcesJar()
                    }
                }
            }

            afterEvaluate {
                extensions.configure<PublishingExtension> {
                    publications {
                        create<MavenPublication>("release") {
                            from(project.components["release"])
                            groupId = project.group.toString()
                            artifactId = project.name
                            version = project.version.toString()
                        }
                    }
                }
            }
        }
    }
}

spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint()
    }
    kotlinGradle {
        target("**/*.kts")
        targetExclude("**/build/**")
        ktlint()
    }
}
