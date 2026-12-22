package com.itmecasey.heirloomfields.neoforge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomfields.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One crop, read from {@code species.json} (written by scripts/gen_assets.py). */
public record Species(String id, double days, String climate, double minTemperature, double maxTemperature, List<String> flags) {
    public static final Map<String, Species> ALL = new LinkedHashMap<>();
    public static final List<String> MUSHROOMS = new ArrayList<>();

    static {
        JsonObject root = read();
        for (JsonElement element : root.getAsJsonArray("crops")) {
            JsonObject o = element.getAsJsonObject();
            List<String> flags = new ArrayList<>();
            o.getAsJsonArray("flags").forEach(f -> flags.add(f.getAsString()));
            Species species = new Species(o.get("id").getAsString(), o.get("days").getAsDouble(), o.get("climate").getAsString(),
                    o.get("min").getAsDouble(), o.get("max").getAsDouble(), List.copyOf(flags));
            ALL.put(species.id, species);
        }
        JsonArray mushrooms = root.getAsJsonArray("mushrooms");
        mushrooms.forEach(m -> MUSHROOMS.add(m.getAsString()));
    }

    public boolean regrows() {
        return flags.contains("regrow");
    }

    public boolean climber() {
        return flags.contains("climber");
    }

    public boolean giant() {
        return flags.contains("giant");
    }

    public boolean paddy() {
        return flags.contains("paddy");
    }

    public static Species get(String id) {
        return ALL.get(id);
    }

    private static JsonObject read() {
        String path = "/assets/" + ModInfo.ID + "/species.json";
        try (InputStream in = Species.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
