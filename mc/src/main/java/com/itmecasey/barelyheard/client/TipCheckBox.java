package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.widget.CheckBox;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.network.chat.Component;

/** A check box that says what it does while the pointer is on it. */
public class TipCheckBox extends CheckBox implements HoverInfo {
    private final Component tip;

    public TipCheckBox(int x, int y, BooleanSupplier on, Runnable press, Component name, Component tip) {
        super(x, y, on, press, name);
        this.tip = tip;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        return isMouseOver(mouseX, mouseY) ? List.of(tip) : List.of();
    }
}
