package com.itmecasey.barelyheard.neoforge;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.SelfTest;
import com.itmecasey.barelyheard.script.Bridges;
import com.itmecasey.barelyheard.block.MufflerBlock;
import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.core.Muffling;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Content.ID)
public final class BarelyHeard {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Content.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Content.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Content.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Content.ID);

    private static final List<DeferredBlock<MufflerBlock>> MUFFLERS = new ArrayList<>();

    public BarelyHeard(IEventBus bus, ModContainer container) {
        for (int tier = 1; tier <= Muffling.TIERS; tier++) {
            int number = tier;
            DeferredBlock<MufflerBlock> block = BLOCKS.registerBlock("muffler_" + tier,
                    properties -> new MufflerBlock(number, properties),
                    BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.WOOL));
            MUFFLERS.add(block);
            ITEMS.registerSimpleBlockItem(block);
        }
        DeferredHolder<BlockEntityType<?>, BlockEntityType<MufflerBlockEntity>> entity = ENTITIES.register("muffler",
                () -> BlockEntityType.Builder.of(MufflerBlockEntity::new,
                        MUFFLERS.stream().map(block -> (Block) block.get()).toArray(Block[]::new)).build(null));
        DeferredHolder<MenuType<?>, MenuType<MufflerMenu>> menu = MENUS.register("muffler",
                () -> new MenuType<>(MufflerMenu::new, FeatureFlags.DEFAULT_FLAGS));
        Content.mufflerEntity = entity;
        Content.menu = menu;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                MUFFLERS.forEach(block -> event.accept(block.get()));
            }
        });
        Bridges.install(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get());
        if (Boolean.getBoolean("barelyheard.selftest")) {
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> SelfTest.run(event.getServer()));
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BarelyHeardClient.init(bus, container);
        }
    }
}
