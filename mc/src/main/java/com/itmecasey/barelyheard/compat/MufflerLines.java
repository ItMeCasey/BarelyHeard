package com.itmecasey.barelyheard.compat;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.core.Muffling;
import java.util.List;
import net.minecraft.network.chat.Component;

/** What an in-world info overlay says about a muffler. */
public final class MufflerLines {
    private MufflerLines() {
    }

    public static List<Component> of(MufflerBlockEntity muffler) {
        return List.of(
                Component.translatable("overlay.barelyheard.radius", Muffling.radius(muffler.tier())),
                Component.translatable("overlay.barelyheard.volume", muffler.percent()),
                Component.translatable("overlay.barelyheard.redstone." + muffler.mode()),
                Component.translatable("overlay.barelyheard." + (muffler.enabled() ? "on" : "off")));
    }
}
