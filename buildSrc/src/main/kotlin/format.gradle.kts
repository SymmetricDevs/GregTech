import utils.enableSpotless

plugins {
    id("com.diffplug.spotless")
}

if (project.enableSpotless) {
    spotless {
        encoding("UTF-8")

        format("misc") {
            target(".gitignore")

            trimTrailingWhitespace()
            leadingTabsToSpaces()
            endWithNewline()
        }

        java {
            target("src/main/java/**/*.java", "src/test/java/**/*.java")

            val orderFile = file("spotless.importorder")
            val formatFile = file("spotless.eclipseformat.xml")

            toggleOffOn()
            importOrderFile(orderFile)
            removeUnusedImports()
            endWithNewline()
            eclipse("4.19").configFile(formatFile)
        }
    }
}
