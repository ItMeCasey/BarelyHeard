package com.itmecasey.barelyheard.script;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.core.Muffling;
import com.itmecasey.barelyheard.core.Volumes;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** The {@code BarelyHeard} global. Volumes and sounds are the player's own, so they mean something in client scripts. */
public final class HeardApi {
    private final String owner;

    HeardApi(String owner) {
        this.owner = owner;
    }

    /** {@code soundHeard} or {@code mufflerChanged}; false for any other name. */
    public boolean on(String name, Consumer<Object> listener) {
        return ScriptEvents.on(owner, name, listener);
    }

    /** The percentage a sound plays at after its own, its group's and its mod's sliders. */
    public int volume(String id) {
        return Volumes.percent(Scripts.SETTINGS, id);
    }

    public void setVolume(String id, int percent) {
        Volumes.set(Scripts.SETTINGS, Volumes.Scope.SOUND, id, percent);
    }

    /** A group is a sound id cut to its first two words, such as {@code minecraft:entity.villager}. */
    public void setGroupVolume(String group, int percent) {
        Volumes.set(Scripts.SETTINGS, Volumes.Scope.FAMILY, group, percent);
    }

    public void setModVolume(String modId, int percent) {
        Volumes.set(Scripts.SETTINGS, Volumes.Scope.MOD, modId, percent);
    }

    public void mute(String id) {
        setVolume(id, 0);
    }

    /** Back to normal: removes every slider that touches the sound. */
    public void reset(String id) {
        Volumes.reset(Scripts.SETTINGS, id);
    }

    /** Ids of the sounds heard lately, newest first. Empty on a server. */
    public List<String> recent() {
        return Scripts.recent.get();
    }

    /** How many blocks a muffler of this tier reaches each way. */
    public int radius(int tier) {
        return Muffling.radius(tier);
    }

    /** The muffler at a position, or null if there is none there. */
    public MufflerView muffler(Level level, int x, int y, int z) {
        return level != null && level.getBlockEntity(new BlockPos(x, y, z)) instanceof MufflerBlockEntity muffler
                ? MufflerView.of(muffler) : null;
    }
}
