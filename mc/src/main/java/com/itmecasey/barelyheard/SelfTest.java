package com.itmecasey.barelyheard;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.core.Muffling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Run by CI on a headless server: the blocks, their block entity and their recipes are really there. */
public final class SelfTest {
    private static final Logger LOG = LoggerFactory.getLogger("barelyheard-selftest");
    private static int failures;

    private SelfTest() {
    }

    private static void check(String name, boolean passed) {
        LOG.info("SELFTEST {} {}", passed ? "PASS" : "FAIL", name);
        if (!passed) {
            failures++;
        }
    }

    public static void run(MinecraftServer server) {
        var level = server.overworld();
        BlockPos pos = new BlockPos(0, 100, 0);
        level.getChunkAt(pos);
        for (int tier = 1; tier <= Muffling.TIERS; tier++) {
            String id = Content.ID + ":muffler_" + tier;
            Block block = BuiltInRegistries.BLOCK.stream()
                    .filter(candidate -> BuiltInRegistries.BLOCK.getKey(candidate).toString().equals(id))
                    .findFirst().orElse(Blocks.AIR);
            check(id + " registered", block != Blocks.AIR);
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            boolean placed = level.getBlockEntity(pos) instanceof MufflerBlockEntity muffler && muffler.tier() == tier
                    && muffler.percent() == Muffling.DEFAULT_PERCENT && muffler.enabled();
            check(id + " placed with its settings", placed);
            if (placed) {
                MufflerBlockEntity muffler = (MufflerBlockEntity) level.getBlockEntity(pos);
                muffler.setPercent(250);
                check(id + " volume clamped", muffler.percent() == 100);
                muffler.setMode(Muffling.NEEDS_SIGNAL);
                check(id + " waits for redstone", !muffler.enabled());
                new MufflerMenu(1, muffler).clickMenuButton(null, 40);
                check(id + " menu sets the volume", muffler.percent() == 40);
            }
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        long recipes = server.getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.id().toString().contains(Content.ID + ":muffler_")).count();
        check("five recipes loaded", recipes == Muffling.TIERS);
        LOG.info("SELFTEST DONE failures={}", failures);
        server.halt(false);
    }
}
