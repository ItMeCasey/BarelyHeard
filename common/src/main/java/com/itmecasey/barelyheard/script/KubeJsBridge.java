package com.itmecasey.barelyheard.script;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.Logger;

/**
 * KubeJS support without compiling against it: when KubeJS is installed, a small startup script is written once that puts the
 * same API in {@code global.BarelyHeard}. An existing file is never touched.
 */
public final class KubeJsBridge {
    private static final Logger LOG = Logger.getLogger("barelyheard");

    static final String SCRIPT = "// Written by Barely Heard. Existing files are never overwritten.\n"
            + "global.BarelyHeard = Java.loadClass('com.itmecasey.barelyheard.script.Bridges').KUBEJS\n";

    private KubeJsBridge() {
    }

    public static boolean install(Path gameDir) {
        try {
            Class.forName("dev.latvian.mods.kubejs.KubeJS", false, KubeJsBridge.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("barelyheard.js");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, SCRIPT, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
                LOG.info("Barely Heard: wrote " + file + " so KubeJS scripts get the BarelyHeard global");
            }
        } catch (IOException e) {
            LOG.warning("Barely Heard: could not write the KubeJS helper script: " + e);
        }
        return true;
    }
}
