package com.itmecasey.barelyheard.forge;

import com.itmecasey.barelyheard.SelfTest;
import com.itmecasey.barelyheard.script.Bridges;
import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.version.Registration;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

/** The mod on Forge 1.x; each version has its own entry point, because they are handed the loading context differently. */
final class BarelyHeard {
    private BarelyHeard() {
    }

    static void init(ModLoadingContext context, IEventBus bus) {
        bus.addListener(BarelyHeard::register);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                Registration.MUFFLERS.forEach(block -> event.accept(() -> block));
            }
        });
        Bridges.install(net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get());
        if (Boolean.getBoolean("barelyheard.selftest")) {
            bus.addListener((RegisterGameTestsEvent event) -> event.register(PlaceholderTest.class));
            MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
                SelfTest.run(event.getServer());
                // Forge 1.x crashes and hangs if its game test server is stopped before the first test tick
                Runtime.getRuntime().halt(0);
            });
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BarelyHeardClient.init(context, bus);
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> Registration.blocks(helper::register));
        event.register(Registries.ITEM, helper -> Registration.items(helper::register));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> Registration.blockEntities(
                blocks -> BlockEntityType.Builder.of(MufflerBlockEntity::new, blocks.toArray(Block[]::new))
                        .build(null),
                helper::register));
        event.register(Registries.MENU, helper -> Registration.menus(helper::register));
    }
}
