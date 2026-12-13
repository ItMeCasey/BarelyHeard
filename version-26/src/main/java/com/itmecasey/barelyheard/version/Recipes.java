package com.itmecasey.barelyheard.version;

import net.minecraft.server.MinecraftServer;

public final class Recipes {
    private Recipes() {
    }

    /** How many loaded recipes have this text in their id. */
    public static long count(MinecraftServer server, String part) {
        return server.getRecipeManager().getRecipes().stream().map(holder -> holder.id().toString())
                .filter(id -> id.contains(part)).count();
    }
}
