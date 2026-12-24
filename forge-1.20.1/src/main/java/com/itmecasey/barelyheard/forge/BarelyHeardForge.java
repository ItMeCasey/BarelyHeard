package com.itmecasey.barelyheard.forge;

import com.itmecasey.barelyheard.Content;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Content.ID)
public final class BarelyHeardForge {
    public BarelyHeardForge() {
        BarelyHeard.init(ModLoadingContext.get(), FMLJavaModLoadingContext.get().getModEventBus());
    }
}
