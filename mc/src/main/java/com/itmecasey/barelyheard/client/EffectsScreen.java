package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.Surroundings;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Sound effects by place plus individual per-sound spatial audio controls. */
public class EffectsScreen extends CoreScreen {
    private static final int WIDTH = 260;
    /** Every place with an effect; open ground has none. */
    private static final Surroundings[] PLACES = java.util.Arrays.stream(Surroundings.values())
            .filter(place -> place != Surroundings.OPEN).toArray(Surroundings[]::new);

    private final Screen parent;

    public EffectsScreen(Screen parent) {
        super(Component.translatable("gui.barelyheard.effects"), WIDTH, 232);
        this.parent = parent;
    }

    private static Component name(Surroundings place) {
        return Component.translatable("gui.barelyheard.place." + place.key());
    }

    private static boolean off(Surroundings place) {
        return Heard.SETTINGS.map(Settings.EFFECTS_OFF).containsKey(place.key());
    }

    @Override
    public void onClose() {
        Mc.open(parent);
    }

    private List<ScrollList.Entry> rows() {
        List<ScrollList.Entry> rows = new ArrayList<>();
        for (Surroundings place : PLACES) {
            rows.add(new ScrollList.Entry(new ItemStack(off(place) ? Items.GUNPOWDER : Items.GLOWSTONE_DUST),
                    name(place)));
        }
        return rows;
    }

    @Override
    protected void initWidgets() {
        int left = panelLeft() + 8;
        int top = panelTop() + 20;
        int col2 = left + 124;
        addRenderableWidget(new TipCheckBox(left, top, () -> Heard.SETTINGS.on(Settings.EFFECTS),
                () -> Heard.SETTINGS.toggle(Settings.EFFECTS),
                Component.translatable("gui.barelyheard.effects"),
                Component.translatable("gui.barelyheard.tip.effects")));
        addRenderableWidget(new TextButton(col2, top, WIDTH - 140,
                Component.translatable("gui.barelyheard.ambience"), () -> Mc.open(new AmbienceScreen(this))));
        addRenderableWidget(new ValueSlider(left + 64, top + 16, WIDTH - 80, 0, 100,
                () -> Heard.SETTINGS.number(Settings.EFFECT_STRENGTH),
                value -> Heard.SETTINGS.set(Settings.EFFECT_STRENGTH, value),
                Component.translatable("gui.barelyheard.strength")));

        // Individual spatial audio toggles
        addRenderableWidget(new TipCheckBox(left, top + 34, () -> Heard.SETTINGS.on(Settings.OCCLUSION),
                () -> Heard.SETTINGS.toggle(Settings.OCCLUSION),
                Component.translatable("gui.barelyheard.walls"),
                Component.translatable("gui.barelyheard.tip.walls")));
        addRenderableWidget(new TipCheckBox(col2, top + 34, () -> Heard.SETTINGS.on(Settings.AIR_ABSORPTION),
                () -> Heard.SETTINGS.toggle(Settings.AIR_ABSORPTION),
                Component.translatable("gui.barelyheard.distance"),
                Component.translatable("gui.barelyheard.tip.air_absorption")));
        addRenderableWidget(new TipCheckBox(left, top + 49, () -> Heard.SETTINGS.on(Settings.HRTF),
                () -> Heard.SETTINGS.toggle(Settings.HRTF),
                Component.translatable("gui.barelyheard.hrtf"),
                Component.translatable("gui.barelyheard.tip.hrtf")));
        addRenderableWidget(new TipCheckBox(col2, top + 49, () -> Heard.SETTINGS.on(Settings.SPEED_OF_SOUND),
                () -> Heard.SETTINGS.toggle(Settings.SPEED_OF_SOUND),
                Component.translatable("gui.barelyheard.speed_delay"),
                Component.translatable("gui.barelyheard.tip.speed_delay")));
        addRenderableWidget(new ValueSlider(left + 64, top + 66, WIDTH - 80, 50, 300,
                () -> Heard.SETTINGS.number(Settings.ROLLOFF),
                value -> Heard.SETTINGS.set(Settings.ROLLOFF, value),
                Component.translatable("gui.barelyheard.rolloff_pct")));

        // a click turns a place on or off
        addRenderableWidget(new ScrollList(left, top + 90, WIDTH - 16, 112, this::rows, () -> -1,
                index -> Heard.SETTINGS.put(Settings.EFFECTS_OFF, PLACES[index].key(),
                        off(PLACES[index]) ? null : "off")));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        canvas.text(Component.translatable("gui.barelyheard.strength"), panelLeft() + 8, panelTop() + 38,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.barelyheard.rolloff"), panelLeft() + 8, panelTop() + 88,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.barelyheard.now", name(Place.here())), panelLeft() + 8,
                panelTop() + 100, canvas.color(Color.TEXT_MUTED));
    }
}
