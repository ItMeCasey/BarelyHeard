package com.itmecasey.barelyheard.forge;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.SelfTest;
import com.itmecasey.barelyheard.script.Bridges;
import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.version.Registration;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Content.ID)
public final class BarelyHeard {
    public BarelyHeard(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        RegisterEvent.getBus(bus).addListener(BarelyHeard::register);
        BuildCreativeModeTabContentsEvent.BUS.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                Registration.MUFFLERS.forEach(block -> event.accept(block));
            }
        });
        Bridges.install(net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get());
        if (Boolean.getBoolean("barelyheard.selftest")) {
            ServerStartedEvent.BUS.addListener((ServerStartedEvent event) -> SelfTest.run(event.getServer()));
        }
        if (FMLEnvironment.dist.isClient()) {
            BarelyHeardClient.init(context);
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> Registration.blocks(helper::register));
        event.register(Registries.ITEM, helper -> Registration.items(helper::register));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> Registration.blockEntities(
                blocks -> new BlockEntityType<>(MufflerBlockEntity::new, blocks), helper::register));
        event.register(Registries.MENU, helper -> Registration.menus(helper::register));
    }
}
