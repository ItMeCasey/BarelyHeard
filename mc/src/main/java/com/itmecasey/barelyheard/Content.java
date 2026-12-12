package com.itmecasey.barelyheard;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.block.MufflerMenu;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** What each loader registers, handed to the shared code. */
public final class Content {
    public static final String ID = "barelyheard";

    public static Supplier<MenuType<MufflerMenu>> menu;
    public static Supplier<BlockEntityType<MufflerBlockEntity>> mufflerEntity;

    private Content() {
    }
}
