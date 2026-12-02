package com.blockfilter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BlockFilterConfig {
    public enum FilterMode {
        HIDE,
        TRANSLUCENT
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("blockfilter.json");

    private static volatile boolean enabled = false;
    private static volatile FilterMode mode = FilterMode.HIDE;
    private static volatile int translucentPercent = 25;
    private static volatile boolean yFilterEnabled = false;
    private static volatile int minY = -64;
    private static volatile int maxY = 320;
    private static volatile Set<Block> visibleBlocks = Collections.emptySet();

    private BlockFilterConfig() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        if (enabled != value) {
            enabled = value;
            save();
            reloadChunks();
        }
    }

    public static boolean toggleEnabled() {
        boolean next = !enabled;
        enabled = next;
        save();
        reloadChunks();
        return next;
    }

    public static FilterMode getMode() {
        return mode;
    }

    public static void setMode(FilterMode nextMode) {
        if (mode != nextMode) {
            mode = nextMode;
            save();
            if (enabled) {
                reloadChunks();
            }
        }
    }

    public static FilterMode toggleMode() {
        FilterMode next = (mode == FilterMode.HIDE) ? FilterMode.TRANSLUCENT : FilterMode.HIDE;
        setMode(next);
        return next;
    }

    public static int getTranslucentPercent() {
        return translucentPercent;
    }

    public static void setTranslucentPercent(int percent) {
        int clamped = Math.max(0, Math.min(100, percent));
        if (translucentPercent != clamped) {
            translucentPercent = clamped;
            save();
            if (enabled && mode == FilterMode.TRANSLUCENT) {
                reloadChunks();
            }
        }
    }

    public static int getTranslucentAlpha() {
        return (int) Math.round(translucentPercent * 2.55);
    }

    public static boolean isYFilterEnabled() {
        return yFilterEnabled;
    }

    public static void setYFilterEnabled(boolean value) {
        if (yFilterEnabled != value) {
            yFilterEnabled = value;
            save();
            if (enabled) {
                reloadChunks();
            }
        }
    }

    public static boolean toggleYFilter() {
        boolean next = !yFilterEnabled;
        setYFilterEnabled(next);
        return next;
    }

    public static int getMinY() {
        return minY;
    }

    public static int getMaxY() {
        return maxY;
    }

    public static void setYRange(int y1, int y2) {
        int nextMin = Math.min(y1, y2);
        int nextMax = Math.max(y1, y2);
        if (minY != nextMin || maxY != nextMax || !yFilterEnabled) {
            minY = nextMin;
            maxY = nextMax;
            yFilterEnabled = true;
            save();
            if (enabled) {
                reloadChunks();
            }
        }
    }

    public static boolean isBlockSelected(Block block) {
        return visibleBlocks.contains(block);
    }

    public static Set<Block> getSelectedBlocks() {
        return visibleBlocks;
    }

    public static synchronized boolean addBlock(Block block) {
        if (block == null || block == Blocks.AIR) {
            return false;
        }
        if (visibleBlocks.contains(block)) {
            return false;
        }
        Set<Block> next = new HashSet<>(visibleBlocks);
        next.add(block);
        visibleBlocks = Collections.unmodifiableSet(next);
        save();
        if (enabled) {
            reloadChunks();
        }
        return true;
    }

    public static synchronized boolean removeBlock(Block block) {
        if (block == null || !visibleBlocks.contains(block)) {
            return false;
        }
        Set<Block> next = new HashSet<>(visibleBlocks);
        next.remove(block);
        visibleBlocks = Collections.unmodifiableSet(next);
        save();
        if (enabled) {
            reloadChunks();
        }
        return true;
    }

    public static synchronized boolean toggleBlock(Block block) {
        if (block == null || block == Blocks.AIR) {
            return false;
        }
        Set<Block> next = new HashSet<>(visibleBlocks);
        boolean added;
        if (next.contains(block)) {
            next.remove(block);
            added = false;
        } else {
            next.add(block);
            added = true;
        }
        visibleBlocks = Collections.unmodifiableSet(next);
        save();
        if (enabled) {
            reloadChunks();
        }
        return added;
    }

    public static synchronized void clearBlocks() {
        if (visibleBlocks.isEmpty()) {
            return;
        }
        visibleBlocks = Collections.emptySet();
        save();
        if (enabled) {
            reloadChunks();
        }
    }

    public static synchronized void setSingleBlock(Block block) {
        if (block == null || block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) {
            return;
        }
        visibleBlocks = Collections.singleton(block);
        enabled = true;
        save();
        reloadChunks();
    }

    public static boolean shouldFilter(BlockState state) {
        return shouldFilter(state, null);
    }

    public static boolean shouldFilter(BlockState state, BlockPos pos) {
        if (!enabled || state == null || state.isAir()) {
            return false;
        }
        Set<Block> selected = visibleBlocks;
        boolean hasBlockFilter = !selected.isEmpty();
        boolean hasYFilter = yFilterEnabled;
        if (!hasBlockFilter && !hasYFilter) {
            return false;
        }
        boolean blockMatches = !hasBlockFilter || selected.contains(state.getBlock());
        boolean yMatches = !hasYFilter || pos == null || (pos.getY() >= minY && pos.getY() <= maxY);
        return !(blockMatches && yMatches);
    }

    public static boolean shouldHide(BlockState state, BlockPos pos) {
        if (!shouldFilter(state, pos)) {
            return false;
        }
        return mode == FilterMode.HIDE || (mode == FilterMode.TRANSLUCENT && translucentPercent <= 0);
    }

    public static boolean shouldHide(BlockState state) {
        return shouldHide(state, null);
    }

    public static boolean shouldMakeTranslucent(BlockState state, BlockPos pos) {
        return mode == FilterMode.TRANSLUCENT && translucentPercent > 0 && shouldFilter(state, pos);
    }

    public static boolean shouldMakeTranslucent(BlockState state) {
        return shouldMakeTranslucent(state, null);
    }

    public static void reloadChunks() {
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(() -> {
                if (client.levelRenderer != null && client.level != null) {
                    client.levelRenderer.invalidateCompiledGeometry(
                            client.level,
                            client.options,
                            client.gameRenderer.mainCamera(),
                            client.getBlockColors()
                    );
                }
            });
        }
    }

    public static synchronized void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }
        try {
            String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();

            if (obj.has("enabled")) {
                enabled = obj.get("enabled").getAsBoolean();
            }
            if (obj.has("mode")) {
                try {
                    mode = FilterMode.valueOf(obj.get("mode").getAsString().toUpperCase());
                } catch (IllegalArgumentException ignored) {
                    mode = FilterMode.HIDE;
                }
            }
            if (obj.has("translucentPercent")) {
                translucentPercent = Math.max(0, Math.min(100, obj.get("translucentPercent").getAsInt()));
            }
            if (obj.has("yFilterEnabled")) {
                yFilterEnabled = obj.get("yFilterEnabled").getAsBoolean();
            }
            if (obj.has("minY")) {
                minY = obj.get("minY").getAsInt();
            }
            if (obj.has("maxY")) {
                maxY = obj.get("maxY").getAsInt();
            }
            Set<Block> loaded = new HashSet<>();
            if (obj.has("blocks") && obj.get("blocks").isJsonArray()) {
                JsonArray arr = obj.getAsJsonArray("blocks");
                for (JsonElement el : arr) {
                    Identifier id = Identifier.tryParse(el.getAsString());
                    if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                        Block block = BuiltInRegistries.BLOCK.getValue(id);
                        if (block != Blocks.AIR) {
                            loaded.add(block);
                        }
                    }
                }
            }
            visibleBlocks = Collections.unmodifiableSet(loaded);
        } catch (Exception e) {
            visibleBlocks = Collections.emptySet();
        }
    }

    public static synchronized void save() {
        JsonObject obj = new JsonObject();
        obj.addProperty("enabled", enabled);
        obj.addProperty("mode", mode.name());
        obj.addProperty("translucentPercent", translucentPercent);
        obj.addProperty("yFilterEnabled", yFilterEnabled);
        obj.addProperty("minY", minY);
        obj.addProperty("maxY", maxY);

        List<String> ids = new ArrayList<>();
        for (Block block : visibleBlocks) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            ids.add(id.toString());
        }
        Collections.sort(ids);

        JsonArray arr = new JsonArray();
        for (String id : ids) {
            arr.add(id);
        }
        obj.add("blocks", arr);

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
