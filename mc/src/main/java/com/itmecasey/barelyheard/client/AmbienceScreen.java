package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelyheard.core.Ambience;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The mod's ambient sounds: biomes and blocks, each with a switch, a volume and a list to turn single ones off. */
public class AmbienceScreen extends CoreScreen {
    private static final int WIDTH = 220;

    private final Screen parent;
    private boolean blocks;

    public AmbienceScreen(Screen parent) {
        super(Component.translatable("gui.barelyheard.ambience"), WIDTH, 216);
        this.parent = parent;
    }

    @Override
    public void onClose() {
        Mc.open(parent);
    }

    private List<String> keys() {
        return blocks ? Ambience.BLOCKS : Ambience.PLACES;
    }

    private String offList() {
        return blocks ? Settings.BLOCKS_OFF : Settings.AMBIENT_OFF;
    }

    private boolean off(String key) {
        return Heard.SETTINGS.map(offList()).containsKey(key);
    }

    private List<ScrollList.Entry> rows() {
        String prefix = blocks ? "gui.barelyheard.block_sound." : "gui.barelyheard.ambient.";
        List<ScrollList.Entry> rows = new ArrayList<>();
        for (String key : keys()) {
            rows.add(new ScrollList.Entry(new ItemStack(off(key) ? Items.GUNPOWDER : Items.GLOWSTONE_DUST),
                    Component.translatable(prefix + key)));
        }
        return rows;
    }

    /** One group's checkbox and volume slider, side by side. */
    private void group(int top, String enabled, String volume, String name) {
        int left = panelLeft() + 8;
        addRenderableWidget(new TipCheckBox(left, top, () -> Heard.SETTINGS.on(enabled),
                () -> Heard.SETTINGS.toggle(enabled), Component.translatable(name), Component.translatable(name)));
        addRenderableWidget(new ValueSlider(left + 70, top, WIDTH - 86, 0, 100,
                () -> Heard.SETTINGS.number(volume), value -> Heard.SETTINGS.set(volume, value),
                Component.translatable("gui.barelyheard.volume")));
    }

    @Override
    protected void initWidgets() {
        int left = panelLeft() + 8;
        int top = panelTop() + 20;
        group(top, Settings.AMBIENT, Settings.AMBIENT_VOLUME, "gui.barelyheard.biomes");
        group(top + 18, Settings.BLOCK_SOUNDS, Settings.BLOCKS_VOLUME, "gui.barelyheard.block_sounds");
        addRenderableWidget(new TextButton(left, top + 40, 100, Component.translatable("gui.barelyheard.biomes"),
                () -> blocks = false));
        addRenderableWidget(new TextButton(left + 104, top + 40, 100,
                Component.translatable("gui.barelyheard.block_sounds"), () -> blocks = true));
        // a click turns one on or off
        addRenderableWidget(new ScrollList(left, top + 56, WIDTH - 16, 130, this::rows, () -> -1, index -> {
            String key = keys().get(index);
            Heard.SETTINGS.put(offList(), key, off(key) ? null : "off");
        }));
    }
}
