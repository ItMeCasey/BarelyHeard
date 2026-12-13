package com.itmecasey.barelyheard.compat.jade;

import com.itmecasey.barelyheard.block.MufflerBlock;
import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.compat.MufflerLines;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** The Fabric builds only: SMWTI has no Fabric build. */
@WailaPlugin
public class HeardJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new Lines(), MufflerBlock.class);
    }

    private static final class Lines implements IBlockComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof MufflerBlockEntity muffler) {
                MufflerLines.of(muffler).forEach(tooltip::add);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.tryParse("barelyheard:muffler");
        }
    }
}
