package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import java.util.LinkedHashSet;
import java.util.Set;

/** The mufflers in loaded chunks. Kept apart from the client code so that block entities can name it on a server. */
public final class Mufflers {
    public static final Set<MufflerBlockEntity> LOADED = new LinkedHashSet<>();

    private Mufflers() {
    }
}
