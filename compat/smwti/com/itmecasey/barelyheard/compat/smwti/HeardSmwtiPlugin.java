package com.itmecasey.barelyheard.compat.smwti;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.compat.MufflerLines;
import com.itmecasey.smwti.api.ClientRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;

/** SMWTI finds this by its annotation, so nothing here loads without SMWTI. */
@SmwtiPlugin
public class HeardSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void registerClient(ClientRegistration registration) {
        registration.block((tooltip, view) -> {
            if (view.entity() instanceof MufflerBlockEntity muffler) {
                MufflerLines.of(muffler).forEach(tooltip::add);
            }
        });
    }
}
