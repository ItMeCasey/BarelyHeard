package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.CheckBox;
import com.itmecasey.barelycore.api.client.widget.RedstoneButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.core.Muffling;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.BlockHitResult;

public class MufflerScreen extends CoreContainerScreen<MufflerMenu> {
    private final BlockPos looking;
    /** What was last asked for, shown until the server says the same. */
    private int wanted = -1;

    public MufflerScreen(MufflerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 78);
        looking = Minecraft.getInstance().hitResult instanceof BlockHitResult hit ? hit.getBlockPos() : null;
    }

    private int percent() {
        if (wanted == menu.percent()) {
            wanted = -1;
        }
        return wanted >= 0 ? wanted : menu.percent();
    }

    @Override
    protected void initWidgets() {
        int left = panelLeft() + 8;
        addRenderableWidget(new ValueSlider(left, panelTop() + 30, 160, 0, 100, this::percent, value -> {
            wanted = value;
            sendButton(value);
        }, Component.translatable("gui.barelyheard.volume")));
        addRenderableWidget(new CheckBox(left, panelTop() + 56, () -> Heard.OUTLINES.contains(looking), () -> {
            if (looking != null && !Heard.OUTLINES.remove(looking)) {
                Heard.OUTLINES.add(looking);
            }
        }, Component.translatable("gui.barelyheard.range")));
        addRenderableWidget(new RedstoneButton(panelLeft() + 154, panelTop() + 52, 14, menu::mode,
                () -> sendButton(MufflerMenu.MODE_BUTTON + (menu.mode() + 1) % 3)));
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(title, 8, 6, canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.barelyheard.radius", Muffling.radius(menu.tier())), 8, 18,
                canvas.color(Color.TEXT_MUTED));
    }
}
