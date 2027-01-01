package com.itmecasey.barelyheard.neoforge;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.client.Heard;
import com.itmecasey.barelyheard.client.MufflerScreen;
import com.itmecasey.barelyheard.client.SoundsScreen;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.version.Mc;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

final class BarelyHeardClient {
    private static final Map<String, ModConfigSpec.ConfigValue<Object>> VALUES = new LinkedHashMap<>();
    private static ModConfigSpec spec;

    private BarelyHeardClient() {
    }

    static void init(IEventBus bus, ModContainer container) {
        spec = spec();
        container.registerConfig(ModConfig.Type.CLIENT, spec);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SoundsScreen(parent));
        bus.addListener((ModConfigEvent.Loading event) -> read(event.getConfig()));
        bus.addListener((ModConfigEvent.Reloading event) -> read(event.getConfig()));
        Heard.SETTINGS.saver(BarelyHeardClient::write);

        bus.addListener((RegisterEvent event) -> {
            if (event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) {
                MenuScreens.ScreenConstructor<MufflerMenu, MufflerScreen> screen = MufflerScreen::new;
                event.register(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(Content.menu.get()),
                        () -> screen);
            }
        });
        bus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(Mc.KEYS);
            Heard.openKey = Mc.key("key.barelyheard.open", 'K');
            Heard.muteKey = Mc.key("key.barelyheard.mute_last");
            Heard.toggleKey = Mc.key("key.barelyheard.visualizer");
            event.register(Heard.openKey);
            event.register(Heard.muteKey);
            event.register(Heard.toggleKey);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Heard.tick());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            if (event.getScreen() instanceof SoundOptionsScreen screen) {
                event.addListener(Button.builder(Component.translatable("gui.barelyheard.title"),
                        button -> Mc.open(new SoundsScreen(screen))).bounds(screen.width - 106, 6, 100, 20).build());
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ModConfigSpec spec() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        for (Settings.Option option : Settings.options()) {
            Object value = switch (option.kind()) {
                case BOOL -> builder.define(option.key(), (boolean) (Boolean) option.fallback());
                case INT -> builder.defineInRange(option.key(), (int) (Integer) option.fallback(), option.min(),
                        option.max());
                case LIST -> builder.defineListAllowEmpty(option.key(), List.<String>of(), () -> "",
                        entry -> entry instanceof String);
            };
            VALUES.put(option.key(), (ModConfigSpec.ConfigValue) value);
        }
        return builder.build();
    }

    private static void read(ModConfig config) {
        if (config.getSpec() == spec) {
            VALUES.forEach((key, value) -> Heard.SETTINGS.load(key, value.get()));
        }
    }

    private static void write() {
        if (spec.isLoaded()) {
            VALUES.forEach((key, value) -> value.set(Heard.SETTINGS.raw(key)));
            spec.save();
        }
    }
}
