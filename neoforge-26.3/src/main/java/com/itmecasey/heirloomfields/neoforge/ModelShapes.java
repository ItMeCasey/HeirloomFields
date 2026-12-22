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
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The one box of a block state: its blockstate file picks the models, shapes.json (written from those models by
 * scripts/gen_shapes.py) gives the average size of each, and the state's box goes around them. Built once for each state.
 */
public final class ModelShapes {
    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();
    private static final Map<String, JsonObject> FILES = new ConcurrentHashMap<>();

    private ModelShapes() {
    }

    public static VoxelShape of(BlockState state) {
        VoxelShape shape = SHAPES.get(state);
        return shape != null ? shape : SHAPES.computeIfAbsent(state, ModelShapes::build);
    }

    private static VoxelShape build(BlockState state) {
        String block = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        JsonObject file = file("blockstates/" + block + ".json");
        if (file.has("variants")) {
            for (var variant : file.getAsJsonObject("variants").entrySet()) {
                if (Arrays.stream(variant.getKey().split(",")).filter(pair -> !pair.isEmpty())
                        .allMatch(pair -> is(state, pair.substring(0, pair.indexOf('=')), pair.substring(pair.indexOf('=') + 1)))) {
                    return box(model(variant.getValue().getAsJsonObject()));
                }
            }
            throw new IllegalStateException("no model for " + state);
        }
        AABB around = null;
        for (JsonElement element : file.getAsJsonArray("multipart")) {
            JsonObject part = element.getAsJsonObject();
            if (!part.has("when") || matches(state, part.getAsJsonObject("when"))) {
                AABB next = model(part.getAsJsonObject("apply"));
                around = around == null ? next : around.minmax(next);
            }
        }
        return around == null ? Shapes.empty() : box(around);
    }

    private static VoxelShape box(AABB pixels) {
        return Block.box(pixels.minX, pixels.minY, pixels.minZ, pixels.maxX, pixels.maxY, pixels.maxZ);
    }

    private static boolean matches(BlockState state, JsonObject when) {
        if (when.has("OR")) {
            return when.getAsJsonArray("OR").asList().stream().anyMatch(c -> matches(state, c.getAsJsonObject()));
        }
        if (when.has("AND")) {
            return when.getAsJsonArray("AND").asList().stream().allMatch(c -> matches(state, c.getAsJsonObject()));
        }
        return when.entrySet().stream().allMatch(e -> is(state, e.getKey(), e.getValue().getAsString()));
    }

    private static boolean is(BlockState state, String name, String value) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals(name)) {
                return Arrays.asList(value.split("\\|")).contains(valueName(state, property));
            }
        }
        return false;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    /** One model's box in pixels, turned as the blockstate turns the model. */
    private static AABB model(JsonObject apply) {
        String id = apply.get("model").getAsString();
        JsonArray box = file("shapes.json").getAsJsonArray(id);
        if (box == null) {
            throw new IllegalStateException("shapes.json has no " + id);
        }
        double x0 = box.get(0).getAsDouble(), y0 = box.get(1).getAsDouble(), z0 = box.get(2).getAsDouble();
        double x1 = box.get(3).getAsDouble(), y1 = box.get(4).getAsDouble(), z1 = box.get(5).getAsDouble();
        int turns = apply.has("y") ? apply.get("y").getAsInt() / 90 % 4 : 0;
        for (int i = 0; i < turns; i++) {
            // a quarter turn takes north to east
            double left = 16 - z1, right = 16 - z0;
            z0 = x0;
            z1 = x1;
            x0 = left;
            x1 = right;
        }
        return new AABB(x0, y0, z0, x1, y1, z1);
    }

    private static JsonObject file(String name) {
        return FILES.computeIfAbsent(name, key -> {
            String path = "/assets/" + ModInfo.ID + "/" + key;
            try (InputStream in = ModelShapes.class.getResourceAsStream(path);
                    Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            } catch (IOException | NullPointerException e) {
                throw new IllegalStateException("cannot read " + path, e);
            }
        });
    }
}
