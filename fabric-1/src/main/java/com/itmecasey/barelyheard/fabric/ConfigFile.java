package com.itmecasey.barelyheard.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelyheard.client.Heard;
import com.itmecasey.barelyheard.core.Settings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Fabric has no config system of its own, so the client settings live in one small JSON file. */
final class ConfigFile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigFile() {
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("barelyheard-client.json");
    }

    static void load() {
        Heard.SETTINGS.saver(ConfigFile::save);
        if (!Files.exists(path())) {
            save();
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(path())).getAsJsonObject();
            for (Settings.Option option : Settings.options()) {
                JsonElement value = json.get(option.key());
                if (value != null) {
                    Heard.SETTINGS.load(option.key(), read(option, value));
                }
            }
        } catch (IOException | RuntimeException e) {
            // a broken file leaves the defaults and is rewritten on the next change
            LoggerFactory.getLogger("barelyheard").warn("Could not read {}: {}", path(), e.toString());
        }
    }

    private static Object read(Settings.Option option, JsonElement value) {
        return switch (option.kind()) {
            case BOOL -> value.getAsBoolean();
            case INT -> Math.max(option.min(), Math.min(option.max(), value.getAsInt()));
            case LIST -> {
                List<String> list = new ArrayList<>();
                value.getAsJsonArray().forEach(entry -> list.add(entry.getAsString()));
                yield list;
            }
        };
    }

    private static void save() {
        JsonObject json = new JsonObject();
        for (Settings.Option option : Settings.options()) {
            json.add(option.key(), GSON.toJsonTree(Heard.SETTINGS.raw(option.key())));
        }
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(json));
        } catch (IOException e) {
            LoggerFactory.getLogger("barelyheard").warn("Could not save {}: {}", path(), e.toString());
        }
    }
}
