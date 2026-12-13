package com.itmecasey.barelyheard;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.core.Muffling;
import com.itmecasey.barelyheard.script.Bridges;
import com.itmecasey.barelyheard.script.ScriptEvents;
import com.itmecasey.barelyheard.version.Recipes;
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
                var seen = Bridges.api("SELFTEST").muffler(level, pos.getX(), pos.getY(), pos.getZ());
                check(id + " read by scripts", seen != null && seen.tier() == tier && seen.percent() == 40);
            }
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        long recipes = Recipes.count(server, Content.ID + ":muffler_");
        int[] changes = {0};
        var api = Bridges.api("SELFTEST");
        api.on("mufflerChanged", event -> changes[0]++);
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.stream()
                .filter(block -> BuiltInRegistries.BLOCK.getKey(block).toString().equals(Content.ID + ":muffler_1"))
                .findFirst().orElse(Blocks.AIR).defaultBlockState());
        if (level.getBlockEntity(pos) instanceof MufflerBlockEntity muffler) {
            muffler.setPercent(10);
        }
        ScriptEvents.clear("SELFTEST");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        check("script event on a muffler change", changes[0] == 1);
        api.setVolume("minecraft:entity.cow.ambient", 30);
        check("scripts set a volume", api.volume("minecraft:entity.cow.ambient") == 30);
        api.reset("minecraft:entity.cow.ambient");
        check("scripts reset a volume", api.volume("minecraft:entity.cow.ambient") == 100);
        check("five recipes loaded", recipes == Muffling.TIERS);
        LOG.info("SELFTEST DONE failures={}", failures);
        server.halt(false);
    }
}
