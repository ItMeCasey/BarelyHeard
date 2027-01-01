package com.itmecasey.barelyheard.fabric;

import com.itmecasey.barelyheard.SelfTest;
import com.itmecasey.barelyheard.script.Bridges;
import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.version.Registration;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;

public final class BarelyHeard implements ModInitializer {
    @Override
    public void onInitialize() {
        Registration.blocks((id, block) -> Registry.register(BuiltInRegistries.BLOCK, id, block));
        Registration.items((id, item) -> Registry.register(BuiltInRegistries.ITEM, id, item));
        Registration.blockEntities(
                blocks -> FabricBlockEntityTypeBuilder.create(MufflerBlockEntity::new, blocks.toArray(Block[]::new))
                        .build(),
                (id, type) -> Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, type));
        Registration.menus((id, type) -> Registry.register(BuiltInRegistries.MENU, id, type));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(output -> Registration.MUFFLERS.forEach(output::accept));
        Bridges.install(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir());
        if (Boolean.getBoolean("barelyheard.selftest")) {
            ServerLifecycleEvents.SERVER_STARTED.register(SelfTest::run);
        }
    }
}
