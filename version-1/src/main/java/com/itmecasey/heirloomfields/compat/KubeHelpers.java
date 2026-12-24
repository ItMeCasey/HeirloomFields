package com.itmecasey.heirloomfields.compat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The KubeJS helper scripts. No Minecraft class is touched here: on Fabric this runs before the game loads, so the files
 * are there when KubeJS first reads its startup scripts.
 */
public final class KubeHelpers {
    private KubeHelpers() {
    }

    /** Never overwrites a file that is already there. */
    public static void write(Path gameDir) {
        String scripting = "Java.loadClass('com.itmecasey.heirloomfields.compat.Scripting')";
        file(gameDir, "startup_scripts", scripting + ".startupScriptsLoading()\n"
                + "global.HeirloomFields = " + scripting + ".API\n");
        // the high priority runs it before the scripts that register listeners
        file(gameDir, "server_scripts", scripting + ".serverScriptsLoading()\n");
    }

    private static void file(Path gameDir, String folder, String script) {
        Path file = gameDir.resolve("kubejs").resolve(folder).resolve("heirloomfields.js");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "// priority: 1000000\n// Written by Heirloom Fields; never overwritten.\n" + script,
                        StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            System.out.println("Heirloom Fields: could not write the KubeJS helper script: " + e);
        }
    }
}
