package com.itmecasey.barelyheard.script;

import java.nio.file.Path;

/** The optional script bridges. Called once from each loader's mod constructor. */
public final class Bridges {
    /** What the KubeJS helper script hands out. */
    public static final HeardApi KUBEJS = new HeardApi("KUBEJS");

    private Bridges() {
    }

    public static boolean install(Path gameDir) {
        KubeJsBridge.install(gameDir);
        return ModJsBridge.install(HeardApi::new);
    }

    public static HeardApi api(String owner) {
        return new HeardApi(owner);
    }
}
