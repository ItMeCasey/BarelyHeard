package com.itmecasey.barelyheard.compat;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.core.Muffling;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The information pages every recipe viewer shows for the mufflers. Their recipes are plain crafting recipes. */
public final class MufflerInfo {
    private MufflerInfo() {
    }

    public static void each(BiConsumer<ItemStack, Component> page) {
        for (int tier = 1; tier <= Muffling.TIERS; tier++) {
            String id = Content.ID + ":muffler_" + tier;
            int radius = Muffling.radius(tier);
            BuiltInRegistries.ITEM.stream()
                    .filter((Item item) -> BuiltInRegistries.ITEM.getKey(item).toString().equals(id))
                    .findFirst().ifPresent(item -> page.accept(new ItemStack(item),
                            Component.translatable("info.barelyheard.muffler", radius)));
        }
    }
}
