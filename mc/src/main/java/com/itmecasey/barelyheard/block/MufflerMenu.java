package com.itmecasey.barelyheard.block;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.core.Muffling;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** The muffler's settings. No slots; changes travel as menu button clicks, so it needs no packets of its own. */
public class MufflerMenu extends AbstractContainerMenu {
    /** Button ids 0 to 100 set the volume; the next three set the redstone mode. */
    public static final int MODE_BUTTON = 101;
    private static final int PERCENT = 0;
    private static final int MODE = 1;
    private static final int TIER = 2;

    private final ContainerData data;
    private final MufflerBlockEntity muffler;

    public MufflerMenu(int id, Inventory inventory) {
        this(id, null, new SimpleContainerData(3));
    }

    public MufflerMenu(int id, MufflerBlockEntity muffler) {
        this(id, muffler, new ContainerData() {
            @Override
            public int get(int index) {
                return index == PERCENT ? muffler.percent() : index == MODE ? muffler.mode() : muffler.tier();
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        });
    }

    private MufflerMenu(int id, MufflerBlockEntity muffler, ContainerData data) {
        super(Content.menu.get(), id);
        this.muffler = muffler;
        this.data = data;
        addDataSlots(data);
    }

    public int percent() {
        return data.get(PERCENT);
    }

    public int mode() {
        return data.get(MODE);
    }

    public int tier() {
        return Math.max(1, data.get(TIER));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (muffler == null || id < 0 || id > MODE_BUTTON + Muffling.NEEDS_NO_SIGNAL) {
            return false;
        }
        if (id >= MODE_BUTTON) {
            muffler.setMode(id - MODE_BUTTON);
        } else {
            muffler.setPercent(id);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return muffler == null || !muffler.isRemoved()
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(muffler.getBlockPos())) <= 64;
    }
}
