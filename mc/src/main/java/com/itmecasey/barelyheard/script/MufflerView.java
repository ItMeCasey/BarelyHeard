package com.itmecasey.barelyheard.script;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.core.Muffling;

/** A muffler as scripts see it; {@code redstone} is 0 ignore, 1 needs a signal, 2 needs none. */
public record MufflerView(int x, int y, int z, int tier, int radius, int percent, int redstone, boolean enabled) {
    static MufflerView of(MufflerBlockEntity muffler) {
        var pos = muffler.getBlockPos();
        return new MufflerView(pos.getX(), pos.getY(), pos.getZ(), muffler.tier(), Muffling.radius(muffler.tier()),
                muffler.percent(), muffler.mode(), muffler.enabled());
    }
}
