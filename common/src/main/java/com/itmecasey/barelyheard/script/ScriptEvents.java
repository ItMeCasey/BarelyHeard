package com.itmecasey.barelyheard.script;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Logger;

/** What scripts can listen to: {@code soundHeard} (client) and {@code mufflerChanged} (server). */
public final class ScriptEvents {
    public static final String SOUND_HEARD = "soundHeard";
    public static final String MUFFLER_CHANGED = "mufflerChanged";
    private static final List<String> NAMES = List.of(SOUND_HEARD, MUFFLER_CHANGED);

    private record Listener(String owner, Consumer<Object> call) {
    }

    private static final Map<String, List<Listener>> LISTENERS = new ConcurrentHashMap<>();

    private ScriptEvents() {
    }

    /** {@code owner} is the script type that asked, so that its reload can drop what it added. */
    @SuppressWarnings("unchecked")
    public static boolean on(String owner, String name, Consumer<?> listener) {
        if (listener == null || !NAMES.contains(name)) {
            Logger.getLogger("barelyheard").warning("Barely Heard has no script event " + name);
            return false;
        }
        LISTENERS.computeIfAbsent(name, key -> new CopyOnWriteArrayList<>())
                .add(new Listener(owner, (Consumer<Object>) listener));
        return true;
    }

    public static void clear(String owner) {
        LISTENERS.values().forEach(list -> list.removeIf(listener -> listener.owner().equals(owner)));
    }

    public static boolean listening(String name) {
        List<Listener> list = LISTENERS.get(name);
        return list != null && !list.isEmpty();
    }

    public static void fire(String name, Object event) {
        for (Listener listener : LISTENERS.getOrDefault(name, List.of())) {
            try {
                listener.call().accept(event);
            } catch (RuntimeException | LinkageError e) {
                Logger.getLogger("barelyheard").warning("Script listener for " + name + " failed: " + e);
            }
        }
    }
}
