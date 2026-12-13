package com.itmecasey.barelyheard.compat.rei;

import com.itmecasey.barelyheard.compat.MufflerInfo;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.plugin.client.BuiltinClientPlugin;

public class HeardReiPlugin implements REIClientPlugin {
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        MufflerInfo.each((stack, text) -> BuiltinClientPlugin.getInstance()
                .registerInformation(EntryStacks.of(stack), stack.getHoverName(), lines -> {
                    lines.add(text);
                    return lines;
                }));
    }
}
