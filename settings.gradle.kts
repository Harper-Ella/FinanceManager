pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/central")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://repo.aliyun.com/maven/")
        maven("https://jitpack.io")
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven.aliyun.com/repository/public")
        maven("https://repo.aliyun.com/maven/")
        maven("https://jitpack.io")

        mavenCentral()
    }
}

rootProject.name = "FinanceManager"
include(":app")