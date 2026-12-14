// Shared by every mod made from the template (scripts/sync-template.sh): change it in the template.
plugins {
    kotlin("jvm") apply false
}

stonecutter active "26.3-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // Version- and loader-specific properties from `stonecutter.properties.toml`
    properties {
        tags(version, loader)
    }

    // Constants for Stonecutter comments, e.g. `//? if fabric {`
    constants {
        match(loader, "fabric", "neoforge")
    }

    swaps["mod_version"] = "\"${properties["mod.version"]}\""
    swaps["minecraft"] = "\"${current.version}\""
}
