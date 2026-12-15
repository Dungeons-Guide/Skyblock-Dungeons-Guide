/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2026  cyoung06 (syeyoung)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.mod.dungeon.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonWriter;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import lombok.AllArgsConstructor;
import lombok.Data;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

// positions are absolute world coordinates; the schematic's x/z start at minX/minZ and its y index is the world y
@Data
public class DgRun {
    @AllArgsConstructor @Data
    public static class BlockUpdate {
        @AllArgsConstructor @Data
        public static class BlockUpdateData {
            private BlockPos pos;
            private BlockState block;
        }

        private List<BlockUpdateData> updatedBlocks = new ArrayList<>();
        private long time;
    }

    private UUID uuid;
    private String name;
    private int rot;
    private String dungeon;
    private String correlation;
    private int minX, minZ;
    private short shape;
    private byte color;
    private int secrets;

    private SpongeSchematic schematic;
    private List<BlockUpdate> blockUpdates = new ArrayList<>();

    private JsonElement entities;
    private JsonElement chats;
    private JsonElement interactions;
    private JsonElement player;

    public static DgRun read(File file) throws IOException {
        JsonObject json;
        try (Reader reader = new InputStreamReader(new GZIPInputStream(new FileInputStream(file)), StandardCharsets.UTF_8)) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        }

        DgRun run = new DgRun();
        if (json.has("uuid")) run.uuid = UUID.fromString(json.get("uuid").getAsString());
        if (json.has("name")) run.name = json.get("name").getAsString();
        run.rot = json.get("rot").getAsInt();
        run.dungeon = json.get("dungeon").getAsString();
        run.correlation = json.get("correlation").getAsString();
        run.minX = json.get("minX").getAsInt();
        run.minZ = json.get("minZ").getAsInt();
        run.shape = json.get("shape").getAsShort();
        run.color = json.get("color").getAsByte();
        run.secrets = json.get("secrets").getAsInt();
        run.schematic = SpongeSchematic.read(Base64.getDecoder().decode(json.get("schematic").getAsString()));

        JsonObject blockupdates = json.getAsJsonObject("blockupdates");
        List<BlockState> palette = new ArrayList<>();
        for (JsonElement state : blockupdates.getAsJsonArray("palette")) {
            try {
                palette.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state.getAsString(), false).blockState());
            } catch (CommandSyntaxException e) {
                throw new IOException(e);
            }
        }
        for (JsonElement batch : blockupdates.getAsJsonArray("batches")) {
            List<BlockUpdate.BlockUpdateData> list = new ArrayList<>();
            for (JsonElement block : batch.getAsJsonObject().getAsJsonArray("blocks")) {
                JsonArray data = block.getAsJsonArray();
                list.add(new BlockUpdate.BlockUpdateData(new BlockPos(data.get(0).getAsInt(), data.get(1).getAsInt(), data.get(2).getAsInt()), palette.get(data.get(3).getAsInt())));
            }
            run.blockUpdates.add(new BlockUpdate(list, batch.getAsJsonObject().get("time").getAsLong()));
        }

        run.entities = json.get("entities");
        run.chats = json.get("chats");
        run.interactions = json.get("interactions");
        run.player = json.get("player");
        return run;
    }

    public void write(File file) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            write(out);
        }
    }

    public void write(OutputStream out) throws IOException {
        JsonObject json = new JsonObject();
        if (uuid != null) json.addProperty("uuid", uuid.toString());
        if (name != null) json.addProperty("name", name);
        json.addProperty("rot", rot);
        json.addProperty("dungeon", dungeon);
        json.addProperty("correlation", correlation);
        json.addProperty("minX", minX);
        json.addProperty("minZ", minZ);
        json.addProperty("shape", shape);
        json.addProperty("color", color);
        json.addProperty("secrets", secrets);
        json.add("entities", entities);
        json.add("blockupdates", blockUpdatesJson());
        json.add("chats", chats);
        json.add("interactions", interactions);
        json.add("player", player);
        json.addProperty("version", "3");
        json.addProperty("schematic", Base64.getEncoder().encodeToString(schematic.write()));

        Gson gson = new GsonBuilder().disableHtmlEscaping().create();
        try (JsonWriter jsonWriter = new JsonWriter(new OutputStreamWriter(new GZIPOutputStream(out), StandardCharsets.UTF_8))) {
            gson.toJson(json, jsonWriter);
        }
    }

    private JsonObject blockUpdatesJson() {
        List<String> palette = new ArrayList<>();
        Map<BlockState, Integer> paletteIndices = new HashMap<>();
        JsonArray batches = new JsonArray();
        for (BlockUpdate blockUpdate : blockUpdates) {
            JsonArray blocks = new JsonArray();
            for (BlockUpdate.BlockUpdateData data : blockUpdate.getUpdatedBlocks()) {
                int index = paletteIndices.computeIfAbsent(data.getBlock(), state -> {
                    palette.add(BlockStateParser.serialize(state));
                    return palette.size() - 1;
                });
                JsonArray block = new JsonArray();
                block.add(data.getPos().getX());
                block.add(data.getPos().getY());
                block.add(data.getPos().getZ());
                block.add(index);
                blocks.add(block);
            }
            JsonObject batch = new JsonObject();
            batch.addProperty("time", blockUpdate.getTime());
            batch.add("blocks", blocks);
            batches.add(batch);
        }
        JsonArray paletteJson = new JsonArray();
        palette.forEach(paletteJson::add);
        JsonObject result = new JsonObject();
        result.add("palette", paletteJson);
        result.add("batches", batches);
        return result;
    }
}
