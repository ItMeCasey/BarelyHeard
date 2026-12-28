package com.itmecasey.barelyheard.fabric;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.client.Heard;
import com.itmecasey.barelyheard.client.MufflerScreen;
import com.itmecasey.barelyheard.client.SoundsScreen;
import com.itmecasey.barelyheard.version.Mc;
import com.itmecasey.barelyheard.version.SoundMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;

public final class BarelyHeardClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigFile.load();
        MenuScreens.register(Content.menu.get(), MufflerScreen::new);
        Heard.openKey = Mc.key("key.barelyheard.open", 'K');
        Heard.muteKey = Mc.key("key.barelyheard.mute_last");
        Heard.toggleKey = Mc.key("key.barelyheard.visualizer");
        KeyBindingHelper.registerKeyBinding(Heard.openKey);
        KeyBindingHelper.registerKeyBinding(Heard.muteKey);
        KeyBindingHelper.registerKeyBinding(Heard.toggleKey);
        ClientTickEvents.END_CLIENT_TICK.register(client -> Heard.tick());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (SoundMenu.is(screen)) {
                Screens.getButtons(screen).add(Button.builder(Component.translatable("gui.barelyheard.title"),
                        button -> Mc.open(new SoundsScreen(screen))).bounds(width - 106, 6, 100, 20).build());
            }
        });
    }
}
