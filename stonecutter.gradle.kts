// The active version's sources are checked into src/.
// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter active "26.3"

stonecutter parameters {
    // Allows using /*$ mod_version*/ and /*$ minecraft*/ swaps in sources
    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    swaps["minecraft"] = "\"${current.version}\";"
}
