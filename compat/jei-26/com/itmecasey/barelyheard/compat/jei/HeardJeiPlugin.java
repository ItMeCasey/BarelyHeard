package com.itmecasey.barelyheard.compat.jei;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.compat.MufflerInfo;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;

/** JEI finds this by its annotation; BEI's JEI bridge runs it too. */
@JeiPlugin
public class HeardJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(Content.ID, "jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        MufflerInfo.each(registration::addItemStackInfo);
    }
}
