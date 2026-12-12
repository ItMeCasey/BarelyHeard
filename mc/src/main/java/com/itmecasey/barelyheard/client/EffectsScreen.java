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

/** Sound effects by place: on or off, how strong, and which places get them. */
public class EffectsScreen extends CoreScreen {
    private static final int WIDTH = 220;
    /** Every place with an effect; open ground has none. */
    private static final Surroundings[] PLACES = java.util.Arrays.stream(Surroundings.values())
            .filter(place -> place != Surroundings.OPEN).toArray(Surroundings[]::new);

    private final Screen parent;

    public EffectsScreen(Screen parent) {
        super(Component.translatable("gui.barelyheard.effects"), WIDTH, 216);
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
        addRenderableWidget(new TipCheckBox(left, top, () -> Heard.SETTINGS.on(Settings.EFFECTS),
                () -> Heard.SETTINGS.toggle(Settings.EFFECTS),
                Component.translatable("gui.barelyheard.effects"),
                Component.translatable("gui.barelyheard.tip.effects")));
        addRenderableWidget(new ValueSlider(left + 70, top + 16, WIDTH - 86, 0, 100,
                () -> Heard.SETTINGS.number(Settings.EFFECT_STRENGTH),
                value -> Heard.SETTINGS.set(Settings.EFFECT_STRENGTH, value),
                Component.translatable("gui.barelyheard.strength")));
        addRenderableWidget(new TextButton(left + 70, top, WIDTH - 86,
                Component.translatable("gui.barelyheard.ambience"), () -> Mc.open(new AmbienceScreen(this))));
        // a click turns a place on or off
        addRenderableWidget(new ScrollList(left, top + 46, WIDTH - 16, 140, this::rows, () -> -1,
                index -> Heard.SETTINGS.put(Settings.EFFECTS_OFF, PLACES[index].key(),
                        off(PLACES[index]) ? null : "off")));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        canvas.text(Component.translatable("gui.barelyheard.strength"), panelLeft() + 8, panelTop() + 38,
                canvas.color(Color.TEXT));
        canvas.text(Component.translatable("gui.barelyheard.now", name(Place.here())), panelLeft() + 8,
                panelTop() + 54, canvas.color(Color.TEXT_MUTED));
    }
}
