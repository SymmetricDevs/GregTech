import utils.modVersion

plugins {
    id("gregtech")
}

dependencies {
    // Define the dependencies alias in `./gradle/libs.versions.toml` first and then use them here.
    // Published dependencies
    api(libs.codechickenlib)
    api(libs.modularui) { isTransitive = false }
    api(libs.groovyscript) { isTransitive = false }
    api(libs.bogosorter)
    api(libs.keybindingpatch)
    api(libs.crafttweaker)
    api(libs.ae2uel) { isTransitive = false }
    api(libs.ctm)

    // Non-published dependencies
    // Change any to devOnlyNonPublishable to test them in-game.
    compileOnly(libs.journerymap)
    compileOnly(libs.voxelmap)
    compileOnly(libs.xaero)
    devOnlyNonPublishable(mod.of(libs.ftblibrary))
    devOnlyNonPublishable(mod.of(libs.ftbutilities))
    compileOnly(mod.of(libs.opencomputers))
    compileOnly(mod.of(libs.hwyla))
    compileOnly(mod.of(libs.baubles))
    compileOnly(mod.of(libs.forestry))
    compileOnly(mod.of(libs.chisel))
    compileOnly(mod.of(libs.littletiles))
    compileOnly(mod.of(libs.creativecore))

    // Mods with Soft compat but which have no need to be in code, such as isModLoaded() checks and getModItem() recipes.
    // Uncomment any of these to test them in-game.

    // runtimeOnlyNonPublishable(mod.of(libs.beebetteratbees))
    // runtimeOnlyNonPublishable(mod.of(libs.jeibees))
    // runtimeOnlyNonPublishable(mod.of(libs.binnies))
    // runtimeOnlyNonPublishable(mod.of(libs.magicbees))
    // runtimeOnlyNonPublishable(mod.of(libs.gendustry))
    // runtimeOnlyNonPublishable(mod.of(libs.bdlib))
}

minecraft {
    injectedTags.put("DEP_VERSION_STRING", "required-after:gregtech@[${project.modVersion},);")
}

configurations {
    compileOnly {
        // exclude GNU trove, FastUtil is superior and still updated
        exclude(group = "net.sf.trove4j", module = "trove4j")
        // exclude javax.annotation from findbugs, jetbrains annotations are superior
        exclude(group = "com.google.code.findbugs", module = "jsr305")
        // exclude scala as we don't use it for anything and causes import confusion
        exclude(group = "org.scala-lang")
        exclude(group = "org.scala-lang.modules")
        exclude(group = "org.scala-lang.plugins")
    }
}
