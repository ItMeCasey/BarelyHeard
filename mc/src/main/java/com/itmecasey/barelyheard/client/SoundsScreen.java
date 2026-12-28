package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.SearchBox;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelyheard.core.Volumes;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Volume sliders for single sounds, sound families and whole mods. */
public class SoundsScreen extends CoreScreen {
    private static final int WIDTH = 270;
    private static final String[] TABS = {"recent", "sounds", "groups", "mods"};

    private final Screen parent;
    private int tab;
    private String search = "";
    /** Lists only the sounds, groups or mods whose volume is not the normal one. */
    private boolean changedOnly;
    private int selected = -1;
    /** On the recent tab, which of the chosen sound's three sliders is being set. */
    private Volumes.Scope recentScope = Volumes.Scope.SOUND;
    private List<String> names = List.of();
    /** What a muted slider was at before the Mute button, so Unmute can put it back. */
    private final Map<String, Integer> beforeMute = new HashMap<>();
    private TextButton mute;

    public SoundsScreen() {
        this(null);
    }

    public SoundsScreen(Screen parent) {
        super(Component.translatable("gui.barelyheard.title"), WIDTH, 216);
        this.parent = parent;
    }

    @Override
    public void onClose() {
        if (parent != null) {
            Mc.open(parent);
        } else {
            super.onClose();
        }
    }

    private Volumes.Scope scope() {
        return switch (tab) {
            case 1 -> Volumes.Scope.SOUND;
            case 2 -> Volumes.Scope.FAMILY;
            case 3 -> Volumes.Scope.MOD;
            default -> recentScope;
        };
    }

    private void refill() {
        List<String> all = tab == 0 ? Heard.recent() : Mc.allSounds();
        if (tab >= 2) {
            TreeSet<String> groups = new TreeSet<>();
            all.forEach(id -> groups.add(scope().of(id)));
            all = new ArrayList<>(groups);
        }
        String wanted = search.toLowerCase(Locale.ROOT);
        names = all.stream().filter(name -> wanted.isEmpty() || name.toLowerCase(Locale.ROOT).contains(wanted)
                || Heard.name(name).getString().toLowerCase(Locale.ROOT).contains(wanted))
                .filter(name -> !changedOnly || volume(name) != Volumes.NORMAL).toList();
    }

    /** What a row of the open tab is set to, counting on the recent tab every slider that touches the sound. */
    private int volume(String name) {
        if (tab == 0) {
            return Volumes.percent(Heard.SETTINGS, name);
        }
        Integer value = Volumes.get(Heard.SETTINGS, scope(), name);
        return value == null ? Volumes.NORMAL : value;
    }

    /** The name the selected slider is filed under, or null with nothing selected. */
    private String chosen() {
        if (selected < 0 || selected >= names.size()) {
            return null;
        }
        return tab == 0 ? recentScope.of(names.get(selected)) : names.get(selected);
    }

    private List<ScrollList.Entry> entries() {
        List<ScrollList.Entry> rows = new ArrayList<>(names.size());
        for (String name : names) {
            int value = volume(name);
            String label = name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
            if (tab == 0) {
                label = Heard.name(name).getString();
            }
            boolean set = value != Volumes.NORMAL;
            String text = set ? value + "%  " + label : label;
            rows.add(new ScrollList.Entry(new ItemStack(set ? Items.REDSTONE_TORCH : Items.NOTE_BLOCK),
                    Component.literal(text)));
        }
        return rows;
    }

    @Override
    protected void initWidgets() {
        int left = panelLeft() + 8;
        int top = panelTop() + 20;
        int[] widths = {38, 38, 38, 30};
        int x = left;
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            addRenderableWidget(new TextButton(x, top, widths[i],
                    Component.translatable("gui.barelyheard.tab." + TABS[i]), () -> {
                tab = index;
                selected = -1;
                refill();
            }));
            x += widths[i] + 2;
        }
        addRenderableWidget(new TextButton(x, top, 54,
                Component.translatable("gui.barelyheard.visualizer"), () -> Mc.open(new VisualizerScreen(this))));
        addRenderableWidget(new TextButton(x + 56, top, left + WIDTH - 16 - x - 56,
                Component.translatable("gui.barelyheard.effects"), () -> Mc.open(new EffectsScreen(this))));
        addRenderableWidget(new SearchBox(left, top + 16, WIDTH - 90, text -> {
            search = text;
            selected = -1;
            refill();
        }));
        addRenderableWidget(new TipCheckBox(left + WIDTH - 86, top + 17, () -> changedOnly, () -> {
            changedOnly = !changedOnly;
            selected = -1;
            refill();
        }, Component.translatable("gui.barelyheard.changed"),
                Component.translatable("gui.barelyheard.tip.changed")));
        refill();
        addRenderableWidget(new ScrollList(left, top + 32, WIDTH - 16, 110, this::entries, () -> selected,
                index -> selected = index));
        int controls = top + 160;
        addRenderableWidget(new ValueSlider(left, controls, 120, 0, Volumes.MAX, () -> {
            String name = chosen();
            Integer value = name == null ? null : Volumes.get(Heard.SETTINGS, scope(), name);
            return value == null ? Volumes.NORMAL : value;
        }, value -> {
            if (chosen() != null) {
                Volumes.set(Heard.SETTINGS, scope(), chosen(), value);
            }
        }, Component.translatable("gui.barelyheard.volume")));
        mute = addRenderableWidget(new TextButton(left + 123, controls, 42,
                Component.translatable("gui.barelyheard.mute"), this::toggleMute));
        addRenderableWidget(new TextButton(left + 168, controls, 36,
                Component.translatable("gui.barelyheard.reset"), () -> {
            if (chosen() == null) {
                return;
            }
            // a heard sound goes back to normal outright, or a louder group would take over from the slider removed
            if (tab == 0) {
                Volumes.reset(Heard.SETTINGS, names.get(selected));
            } else {
                Volumes.set(Heard.SETTINGS, scope(), chosen(), null);
            }
            if (changedOnly) {
                selected = -1;
                refill();
            }
        }));
        addRenderableWidget(new TextButton(left + 207, controls, WIDTH - 16 - 207,
                Component.translatable("gui.barelyheard.scope"), () -> {
            if (tab == 0) {
                recentScope = Volumes.Scope.values()[(recentScope.ordinal() + 1) % 3];
            }
        }));
    }

    private boolean muted() {
        String name = chosen();
        return name != null && Integer.valueOf(0).equals(Volumes.get(Heard.SETTINGS, scope(), name));
    }

    private void toggleMute() {
        String name = chosen();
        if (name == null) {
            return;
        }
        String key = scope() + " " + name;
        if (muted()) {
            Volumes.set(Heard.SETTINGS, scope(), name, beforeMute.remove(key));
        } else {
            Integer before = Volumes.get(Heard.SETTINGS, scope(), name);
            if (before != null) {
                beforeMute.put(key, before);
            }
            Volumes.set(Heard.SETTINGS, scope(), name, 0);
        }
    }

    @Override
    protected void updateWidgets() {
        mute.setMessage(Component.translatable(muted() ? "gui.barelyheard.unmute" : "gui.barelyheard.mute"));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        String name = chosen();
        if (name != null) {
            canvas.text(Component.literal(canvas.font().plainSubstrByWidth(name, WIDTH - 16)), panelLeft() + 8,
                    panelTop() + 168, canvas.color(Color.TEXT_MUTED));
        }
    }
}
