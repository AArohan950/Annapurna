pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Annapurna"
include(":app")


// Dependabot security pins (alerts #1-#13).
// AGP 9.5.3 is the latest stable release and ML Kit Translate 17.0.3 has no
// patched successor, so their vulnerable transitive dependencies are pinned
// to the first patched (or a compatible later) version instead of upgrading
// a parent. Buildscript pins cover the AGP/lint/Kotlin plugin classpath;
// project pins cover ML Kit Translate's OkHttp/Okio runtime dependencies.
gradle.beforeProject {
    val patchedBuildscriptDependencies = listOf(
        "org.bouncycastle:bcprov-jdk18on:1.85",
        "org.bouncycastle:bcpkix-jdk18on:1.85",
        "org.jdom:jdom2:2.0.6.1",
        "com.google.guava:guava:33.7.2-jre",
        "org.bitbucket.b_c:jose4j:0.9.6",
        "org.apache.commons:commons-lang3:3.18.0",
        "org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21",
        "org.apache.httpcomponents:httpclient:4.5.14"
    )
    buildscript.configurations.configureEach {
        resolutionStrategy {
            patchedBuildscriptDependencies.forEach { force(it) }
        }
    }
    val patchedProjectDependencies = listOf(
        "com.squareup.okhttp3:okhttp:4.12.0",
        "com.squareup.okio:okio:3.6.0"
    )
    configurations.configureEach {
        resolutionStrategy {
            patchedProjectDependencies.forEach { force(it) }
        }
    }
}
