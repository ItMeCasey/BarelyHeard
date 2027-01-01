package com.itmecasey.barelyheard.version;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.block.MufflerBlock;
import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.core.Muffling;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** The blocks, items and types, made and handed to the loader one registry at a time. Call in this order. */
public final class Registration {
    public static final List<MufflerBlock> MUFFLERS = new ArrayList<>();

    private Registration() {
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Content.ID, name);
    }

    public static void blocks(BiConsumer<Identifier, Block> register) {
        for (int tier = 1; tier <= Muffling.TIERS; tier++) {
            Identifier id = id("muffler_" + tier);
            MufflerBlock block = new MufflerBlock(tier, BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, id)).strength(1.0F).sound(BlockSoundSets.WOOL));
            MUFFLERS.add(block);
            register.accept(id, block);
        }
    }

    public static void items(BiConsumer<Identifier, Item> register) {
        for (MufflerBlock block : MUFFLERS) {
            Identifier id = id("muffler_" + block.tier());
            register.accept(id, new BlockItem(block, new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        }
    }

    /** The loader builds the type, since vanilla keeps the constructor to itself. */
    public static void blockEntities(Function<Set<Block>, BlockEntityType<MufflerBlockEntity>> builder,
            BiConsumer<Identifier, BlockEntityType<?>> register) {
        BlockEntityType<MufflerBlockEntity> type = builder.apply(Set.copyOf(MUFFLERS));
        Content.mufflerEntity = () -> type;
        register.accept(id("muffler"), type);
    }

    public static void menus(BiConsumer<Identifier, MenuType<?>> register) {
        MenuType<MufflerMenu> type = new MenuType<>(MufflerMenu::new, FeatureFlags.DEFAULT_FLAGS);
        Content.menu = () -> type;
        register.accept(id("muffler"), type);
    }
}
