package com.itmecasey.barelyheard.block;

import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.client.Mufflers;
import com.itmecasey.barelyheard.core.Muffling;
import com.itmecasey.barelyheard.script.Scripts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class MufflerBlockEntity extends BlockEntity implements MenuProvider {
    private int percent = Muffling.DEFAULT_PERCENT;
    private int mode = Muffling.IGNORE;
    private boolean enabled = true;

    public MufflerBlockEntity(BlockPos pos, BlockState state) {
        super(Content.mufflerEntity.get(), pos, state);
    }

    public int tier() {
        return getBlockState().getBlock() instanceof MufflerBlock block ? block.tier() : 1;
    }

    public int percent() {
        return percent;
    }

    public int mode() {
        return mode;
    }

    public boolean enabled() {
        return enabled;
    }

    public void setPercent(int value) {
        percent = Math.max(0, Math.min(100, value));
        changed();
    }

    public void setMode(int value) {
        mode = Math.max(0, Math.min(Muffling.NEEDS_NO_SIGNAL, value));
        if (level != null) {
            enabled = Muffling.active(mode, level.hasNeighborSignal(worldPosition));
        }
        changed();
    }

    private void changed() {
        setChanged();
        Scripts.mufflerChanged(this);
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MufflerBlockEntity muffler) {
        boolean now = Muffling.active(muffler.mode, level.hasNeighborSignal(pos));
        if (now != muffler.enabled) {
            muffler.enabled = now;
            muffler.changed();
        }
    }

    // the client keeps a list of loaded mufflers; this is the one place every copy of one passes through
    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide()) {
            Mufflers.LOADED.add(this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null && level.isClientSide()) {
            Mufflers.LOADED.add(this);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MufflerMenu(id, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("percent", percent);
        output.putInt("mode", mode);
        output.putBoolean("enabled", enabled);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        percent = input.getIntOr("percent", Muffling.DEFAULT_PERCENT);
        mode = input.getIntOr("mode", Muffling.IGNORE);
        enabled = input.getBooleanOr("enabled", true);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
