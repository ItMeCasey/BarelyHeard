package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.SearchBox;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.ColorPicker;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SoundKind;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Every visualizer setting: the general ones, one row per kind of sound, and rules for single sounds. */
public class VisualizerScreen extends CoreScreen {
    private static final int WIDTH = 270;
    private static final String[] TABS = {"general", "types", "rules"};
    private static final String[] TOGGLES = {Settings.ENABLED, Settings.SHOW_ICON, Settings.SHOW_DISTANCE,
            Settings.SHOW_METERS, Settings.SHOW_HEIGHT, Settings.SHOW_HEADS, Settings.SHOW_NAME, Settings.SHOW_SILENCED,
            Settings.SHOW_OWN};
    private static final String[] SLIDERS = {Settings.RADIUS, Settings.THICKNESS, Settings.SCALE, Settings.OPACITY, Settings.DURATION,
            Settings.MARKERS, Settings.MIN_VOLUME, Settings.MAX_RANGE};

    private final Screen parent;
    private int tab;
    private int selected = -1;
    private String search = "";
    private List<String> sounds = List.of();

    public VisualizerScreen(Screen parent) {
        super(Component.translatable("gui.barelyheard.visualizer"), WIDTH, 232);
        this.parent = parent;
    }

    private static String shortKey(String key) {
        return key.substring(key.indexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    @Override
    public void onClose() {
        Mc.open(parent);
    }

    /** Sounds that already have a rule first, then what was heard lately, then everything matching a search. */
    private void refill() {
        LinkedHashSet<String> all = new LinkedHashSet<>(Heard.SETTINGS.map(Settings.SOUND_STYLES).keySet());
        all.addAll(Heard.recent());
        if (!search.isEmpty()) {
            all.addAll(Mc.allSounds());
        }
        String wanted = search.toLowerCase(Locale.ROOT);
        sounds = all.stream().filter(id -> id.toLowerCase(Locale.ROOT).contains(wanted)).toList();
    }

    private SoundKind kind() {
        return selected >= 0 && selected < SoundKind.values().length ? SoundKind.values()[selected] : null;
    }

    private String sound() {
        return selected >= 0 && selected < sounds.size() ? sounds.get(selected) : null;
    }

    private Styles.Style style() {
        if (tab == 1) {
            return kind() == null ? null : Styles.kind(Heard.SETTINGS, kind());
        }
        return sound() == null ? null : Styles.sound(Heard.SETTINGS, sound());
    }

    private void style(Styles.Style style) {
        if (tab == 1 && kind() != null) {
            Styles.kind(Heard.SETTINGS, kind(), style);
        } else if (tab == 2 && sound() != null) {
            Styles.sound(Heard.SETTINGS, sound(), style);
        }
    }

    private Component modeName(int mode) {
        String name = mode == Styles.ALWAYS ? "always" : mode == Styles.NEVER ? "never" : "default";
        return Component.translatable("gui.barelyheard.mode." + name);
    }

    private List<ScrollList.Entry> rows() {
        List<ScrollList.Entry> rows = new ArrayList<>();
        if (tab == 1) {
            for (SoundKind kind : SoundKind.values()) {
                Styles.Style style = Styles.kind(Heard.SETTINGS, kind);
                Component name = Component.translatable("gui.barelyheard.kind." + kind.key());
                rows.add(new ScrollList.Entry(new ItemStack(style.never() ? Items.GUNPOWDER : Items.GLOWSTONE_DUST), name));
            }
            return rows;
        }
        for (String id : sounds) {
            Styles.Style style = Styles.sound(Heard.SETTINGS, id);
            Component label = Component.literal(id.replace("minecraft:", ""));
            if (style.mode() != Styles.DEFAULT) {
                label = Component.empty().append(modeName(style.mode())).append(": ").append(label);
            }
            rows.add(new ScrollList.Entry(new ItemStack(Items.NOTE_BLOCK), label));
        }
        return rows;
    }

    @Override
    protected void initWidgets() {
        int left = panelLeft() + 8;
        int top = panelTop() + 20;
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            addRenderableWidget(new TextButton(left + i * 64, top, 62,
                    Component.translatable("gui.barelyheard.tab." + TABS[i]), () -> {
                tab = index;
                selected = -1;
                rebuildWidgets();
            }));
        }
        addRenderableWidget(new TextButton(left + 3 * 64, top, WIDTH - 16 - 3 * 64,
                Component.translatable("gui.barelyheard.place"), () -> Mc.openPlacement(this)));
        if (tab == 0) {
            general(left, top + 18);
        } else {
            list(left, top + 18);
        }
    }

    private void general(int left, int top) {
        for (int i = 0; i < TOGGLES.length; i++) {
            String key = TOGGLES[i];
            addRenderableWidget(new TipCheckBox(left + (i % 2) * 130, top + (i / 2) * 14, () -> Heard.SETTINGS.on(key),
                    () -> Heard.SETTINGS.toggle(key),
                    Component.translatable("gui.barelyheard.show." + shortKey(key)),
                    Component.translatable("gui.barelyheard.tip." + shortKey(key))));
        }
        for (int i = 0; i < SLIDERS.length; i++) {
            String key = SLIDERS[i];
            Settings.Option option = Settings.options().stream().filter(o -> o.key().equals(key)).findFirst()
                    .orElseThrow();
            addRenderableWidget(new ValueSlider(left + 100, top + 74 + i * 14, WIDTH - 116, option.min(),
                    option.max(), () -> Heard.SETTINGS.number(key), value -> Heard.SETTINGS.set(key, value),
                    Component.translatable("gui.barelyheard.show." + shortKey(key))));
        }
    }

    private void list(int left, int top) {
        int listTop = top;
        if (tab == 2) {
            addRenderableWidget(new SearchBox(left, top, WIDTH - 16, text -> {
                search = text;
                selected = -1;
                refill();
            }));
            refill();
            listTop += 16;
        }
        addRenderableWidget(new ScrollList(left, listTop, WIDTH - 16, top + 130 - listTop, this::rows,
                () -> selected, index -> selected = index));
        addRenderableWidget(new ColorPicker(left, top + 134, () -> style() == null ? -1 : Dyes.index(style().color()),
                index -> {
            if (style() != null) {
                style(new Styles.Style(style().mode(), Dyes.color(index)));
            }
        }, Component.translatable("gui.barelyheard.color")));
        addRenderableWidget(new TextButton(left + 110, top + 134, 70, Component.translatable("gui.barelyheard.show"),
                () -> {
            if (style() != null) {
                int mode = tab == 1 ? (style().never() ? Styles.DEFAULT : Styles.NEVER) : (style().mode() + 1) % 3;
                style(new Styles.Style(mode, style().color()));
            }
        }));
        addRenderableWidget(new TextButton(left + 184, top + 134, 70, Component.translatable("gui.barelyheard.reset"),
                () -> style(new Styles.Style(Styles.DEFAULT, 0))));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (tab == 0) {
            for (int i = 0; i < SLIDERS.length; i++) {
                canvas.text(Component.translatable("gui.barelyheard.show." + shortKey(SLIDERS[i])), panelLeft() + 8,
                        panelTop() + 114 + i * 14, canvas.color(Color.TEXT));
            }
        } else if (style() != null) {
            canvas.text(modeName(style().mode()), panelLeft() + 118, panelTop() + 188, canvas.color(Color.TEXT_MUTED));
        }
    }
}
