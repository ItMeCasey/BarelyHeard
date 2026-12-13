package com.itmecasey.barelyheard.compat.emi;

import com.itmecasey.barelyheard.compat.MufflerInfo;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

@EmiEntrypoint
public class HeardEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        MufflerInfo.each((stack, text) -> registry.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(stack)),
                List.of(text), ResourceLocation.tryParse("barelyheard:/info/"
                        + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()))));
    }
}
