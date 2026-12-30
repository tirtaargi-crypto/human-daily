pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "huly"
include(":app", ":core", ":domain", ":data", ":designsystem", ":navigation")
include(":feature:home", ":feature:modules", ":feature:insights", ":feature:profile", ":feature:islamic", ":feature:finance", ":feature:health", ":feature:productivity", ":feature:learning", ":feature:growth")
