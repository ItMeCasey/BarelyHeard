package com.itmecasey.barelyheard.fabric;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.client.Heard;
import com.itmecasey.barelyheard.client.MufflerScreen;
import com.itmecasey.barelyheard.client.SoundsScreen;
import com.itmecasey.barelyheard.version.Mc;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public final class BarelyHeardClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigFile.load();
        MenuScreens.ScreenConstructor<MufflerMenu, MufflerScreen> mufflerScreen = MufflerScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(Content.menu.get()),
                mufflerScreen);
        net.minecraft.client.KeyMapping.Category.register(Mc.KEYS.id());
        Heard.openKey = Mc.key("key.barelyheard.open", 'K');
        Heard.muteKey = Mc.key("key.barelyheard.mute_last");
        Heard.toggleKey = Mc.key("key.barelyheard.visualizer");
        KeyMappingHelper.registerKeyMapping(Heard.openKey);
        KeyMappingHelper.registerKeyMapping(Heard.muteKey);
        KeyMappingHelper.registerKeyMapping(Heard.toggleKey);
        ClientTickEvents.END_CLIENT_TICK.register(client -> Heard.tick());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof SoundOptionsScreen) {
                Screens.getWidgets(screen).add(Button.builder(Component.translatable("gui.barelyheard.title"),
                        button -> Mc.open(new SoundsScreen(screen))).bounds(width - 106, 6, 100, 20).build());
            }
        });
    }
}
