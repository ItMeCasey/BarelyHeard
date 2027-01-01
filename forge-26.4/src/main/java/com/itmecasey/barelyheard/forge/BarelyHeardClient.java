package com.itmecasey.barelyheard.forge;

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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

final class BarelyHeardClient {
    private static final Map<String, ForgeConfigSpec.ConfigValue<Object>> VALUES = new LinkedHashMap<>();
    private static ForgeConfigSpec spec;

    private BarelyHeardClient() {
    }

    static void init(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        spec = spec();
        context.registerConfig(ModConfig.Type.CLIENT, spec);
        ModConfigEvent.Loading.getBus(bus).addListener((ModConfigEvent.Loading event) -> read(event.getConfig()));
        ModConfigEvent.Reloading.getBus(bus).addListener((ModConfigEvent.Reloading event) -> read(event.getConfig()));
        Heard.SETTINGS.saver(BarelyHeardClient::write);

        RegisterEvent.getBus(bus).addListener((RegisterEvent event) -> {
            if (event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) {
                MenuScreens.ScreenConstructor<MufflerMenu, MufflerScreen> screen = MufflerScreen::new;
                event.register(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(Content.menu.get()),
                        () -> screen);
            }
        });
        RegisterKeyMappingsEvent.BUS.addListener((RegisterKeyMappingsEvent event) -> {
            net.minecraft.client.KeyMapping.Category.register(Mc.KEYS.id());
            Heard.openKey = Mc.key("key.barelyheard.open", 'K');
            Heard.muteKey = Mc.key("key.barelyheard.mute_last");
            Heard.toggleKey = Mc.key("key.barelyheard.visualizer");
            event.register(Heard.openKey);
            event.register(Heard.muteKey);
            event.register(Heard.toggleKey);
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> Heard.tick());
        ScreenEvent.Init.Post.BUS.addListener((ScreenEvent.Init.Post event) -> {
            if (event.getScreen() instanceof SoundOptionsScreen screen) {
                event.addListener(Button.builder(Component.translatable("gui.barelyheard.title"),
                        button -> Mc.open(new SoundsScreen(screen))).bounds(screen.width - 106, 6, 100, 20).build());
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ForgeConfigSpec spec() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        for (Settings.Option option : Settings.options()) {
            Object value = switch (option.kind()) {
                case BOOL -> builder.define(option.key(), (boolean) (Boolean) option.fallback());
                case INT -> builder.defineInRange(option.key(), (int) (Integer) option.fallback(), option.min(),
                        option.max());
                case LIST -> builder.defineListAllowEmpty(option.key(), List.<String>of(),
                        entry -> entry instanceof String);
            };
            VALUES.put(option.key(), (ForgeConfigSpec.ConfigValue) value);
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
