package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.core.Muffling;
import com.itmecasey.barelyheard.version.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** The edges of a muffler's cube, drawn with particles for the players who asked for it. */
public final class Outlines {
    private Outlines() {
    }

    static void draw(Minecraft minecraft) {
        for (MufflerBlockEntity muffler : Mufflers.LOADED) {
            BlockPos pos = muffler.getBlockPos();
            if (!Heard.OUTLINES.contains(pos)) {
                continue;
            }
            double reach = Muffling.radius(muffler.tier()) + 0.5;
            double step = Math.max(1, reach / 16);
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.5;
            double z = pos.getZ() + 0.5;
            for (double along = -reach; along <= reach; along += step) {
                for (int a = -1; a <= 1; a += 2) {
                    for (int b = -1; b <= 1; b += 2) {
                        Mc.dot(minecraft.level, x + along, y + a * reach, z + b * reach);
                        Mc.dot(minecraft.level, x + a * reach, y + along, z + b * reach);
                        Mc.dot(minecraft.level, x + a * reach, y + b * reach, z + along);
                    }
                }
            }
        }
    }
}
