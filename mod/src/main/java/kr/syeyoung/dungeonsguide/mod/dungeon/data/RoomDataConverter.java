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

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import com.fasterxml.jackson.dataformat.cbor.databind.CBORMapper;
import kr.syeyoung.dungeonsguide.mod.utils.ArrayUtils;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.Rotation;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class RoomDataConverter {
    // the rotations tied at RoomMatcher's best cost, empty if none fits
    public static List<Integer> matchRotations(DungeonRoomInfo roomInfo, SpongeSchematic capture) {
        List<Integer> best = new ArrayList<>();
        int lowestCost = 10;
        int[][] res = roomInfo.getBlocks();
        for (int rotation = 0; rotation < 4; rotation++) {
            int cost = 0;
            for (int z = 0; z < res.length && cost <= 10; z++) {
                for (int x = 0; x < res[0].length; x++) {
                    int data = res[z][x];
                    if (data == -1) continue;
                    BlockState b = x < capture.getWidth() && z < capture.getLength() ? capture.getBlock(x, 70, z) : null;
                    if (b != null && b.getBlock() == roomInfo.getPaletteState(data).getBlock()) continue;
                    if (++cost > 10) break;
                }
            }
            if (cost < lowestCost) {
                lowestCost = cost;
                best.clear();
            }
            if (cost == lowestCost) best.add(rotation);
            res = ArrayUtils.rotateCounterClockwise(res);
        }
        return best;
    }

    private static boolean inShape(short shape, int x, int z) {
        return (shape >> ((z / 32) * 4 + x / 32) & 1) != 0;
    }

    private static double agreement(SpongeSchematic a, SpongeSchematic b, short shape) {
        int same = 0, total = 0;
        for (int y = 66; y < 100; y += 2) {
            for (int z = 1; z < b.getLength(); z += 2) {
                for (int x = 1; x < b.getWidth(); x += 2) {
                    if (!inShape(shape, x, z)) continue;
                    total++;
                    if (a.getBlock(x, y, z).getBlock() == b.getBlock(x, y, z).getBlock()) same++;
                }
            }
        }
        return total == 0 ? 0 : (double) same / total;
    }

    private static void rotatePointsClockwise(JsonNode node, int length) {
        if (node instanceof ArrayNode array && array.size() == 3 && array.get(0).isInt() && array.get(1).isInt() && array.get(2).isInt()) {
            int x = array.get(0).asInt(), z = array.get(2).asInt();
            array.set(0, IntNode.valueOf(length - z));
            array.set(2, IntNode.valueOf(x));
            return;
        }
        for (JsonNode child : node) rotatePointsClockwise(child, length);
    }

    private static void clearOutsideShape(SpongeSchematic schematic, short shape) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int y = 0; y < schematic.getHeight(); y++)
            for (int z = 0; z < schematic.getLength(); z++)
                for (int x = 0; x < schematic.getWidth(); x++)
                    if (!inShape(shape, x, z)) schematic.setBlock(x, y, z, air);
        schematic.getBlockEntities().removeIf(tag -> {
            int[] pos = ((CompoundTag) tag).getIntArray("Pos").orElse(null);
            return pos == null || !inShape(shape, pos[0], pos[2]);
        });
        schematic.getEntities().removeIf(tag -> {
            ListTag pos = ((CompoundTag) tag).getListOrEmpty("Pos");
            int x = (int) Math.floor(pos.getDoubleOr(0, -1)), z = (int) Math.floor(pos.getDoubleOr(2, -1));
            return x < 0 || z < 0 || x >= schematic.getWidth() || z >= schematic.getLength() || !inShape(shape, x, z);
        });
    }

    public static SpongeSchematic rotateClockwise(SpongeSchematic schematic) {
        int width = schematic.getWidth(), height = schematic.getHeight(), length = schematic.getLength();
        SpongeSchematic rotated = new SpongeSchematic(length, height, width, schematic.getOffset());
        for (int y = 0; y < height; y++) {
            for (int z = 1; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    rotated.setBlock(length - z, y, x, schematic.getBlock(x, y, z).rotate(Rotation.CLOCKWISE_90));
                }
            }
        }
        for (Tag tag : schematic.getBlockEntities()) {
            CompoundTag blockEntity = ((CompoundTag) tag).copy();
            int[] pos = blockEntity.getIntArray("Pos").orElse(null);
            if (pos == null || pos[2] == 0) continue;
            blockEntity.putIntArray("Pos", new int[]{length - pos[2], pos[1], pos[0]});
            rotated.getBlockEntities().add(blockEntity);
        }
        for (Tag tag : schematic.getEntities()) {
            CompoundTag entity = ((CompoundTag) tag).copy();
            ListTag pos = entity.getListOrEmpty("Pos");
            ListTag rotatedPos = new ListTag();
            rotatedPos.add(DoubleTag.valueOf(length + 1 - pos.getDoubleOr(2, 0)));
            rotatedPos.add(DoubleTag.valueOf(pos.getDoubleOr(1, 0)));
            rotatedPos.add(DoubleTag.valueOf(pos.getDoubleOr(0, 0)));
            entity.put("Pos", rotatedPos);
            CompoundTag data = entity.getCompoundOrEmpty("Data");
            ListTag rotation = data.getListOrEmpty("Rotation");
            if (rotation.size() == 2) {
                ListTag rotatedRotation = new ListTag();
                rotatedRotation.add(FloatTag.valueOf(rotation.getFloatOr(0, 0) + 90));
                rotatedRotation.add(FloatTag.valueOf(rotation.getFloatOr(1, 0)));
                data.put("Rotation", rotatedRotation);
            }
            rotated.getEntities().add(entity);
        }
        return rotated;
    }

    private static boolean isEntranceMarker(BlockState state) {
        return state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.SPONGE) || state.is(Blocks.WET_SPONGE);
    }

    private static boolean inEntranceBand(int x, int z) {
        int cellX = x % 32, cellZ = z % 32;
        return cellX <= 3 || cellX >= 29 || cellZ <= 3 || cellZ >= 29;
    }

    // null when done, otherwise why it was skipped
    public static String processCollected(DungeonRoomInfo registered, File captureDir, File outDir, File legacyDir) throws IOException {
        File[] captures = captureDir.listFiles((dir, name) -> name.endsWith(".schem"));
        if (captures == null || captures.length == 0) return "no capture";
        File latest = captures[0];
        for (File capture : captures) if (capture.getName().compareTo(latest.getName()) > 0) latest = capture;

        SpongeSchematic capture;
        try (InputStream in = new GZIPInputStream(new FileInputStream(latest))) {
            capture = SpongeSchematic.read(in.readAllBytes());
        }

        CBORMapper mapper = new CBORMapper();
        DungeonRoomInfo roomInfo = mapper.readValue(mapper.writeValueAsBytes(registered), DungeonRoomInfo.class);
        SpongeSchematic old = roomInfo.getSpongeSchematic();
        if (old == null) return "no old schematic";

        List<Integer> rotations = matchRotations(roomInfo, capture);
        if (rotations.isEmpty()) return "no rotation matches";
        SpongeSchematic best = null;
        double bestAgreement = -1;
        for (int rotation : rotations) {
            SpongeSchematic rotated = capture;
            for (int i = 0; i < rotation; i++) rotated = rotateClockwise(rotated);
            if (rotated.getWidth() != old.getWidth() || rotated.getLength() != old.getLength()) continue;
            double agreement = agreement(rotated, old, roomInfo.getShape());
            if (agreement <= bestAgreement) continue;
            bestAgreement = agreement;
            best = rotated;
        }
        if (best == null) return "size " + capture.getWidth() + "x" + capture.getLength() + " vs " + old.getWidth() + "x" + old.getLength();
        capture = best;

        SpongeSchematic markers = old;
        int oldTurns = 0;
        SpongeSchematic turned = old;
        for (int turns = 1; turns < 4 && bestAgreement < 0.9; turns++) {
            turned = rotateClockwise(turned);
            if (turned.getWidth() != capture.getWidth() || turned.getLength() != capture.getLength()) continue;
            double agreement = agreement(capture, turned, roomInfo.getShape());
            if (agreement <= bestAgreement) continue;
            bestAgreement = agreement;
            oldTurns = turns;
            markers = turned;
        }
        if (oldTurns != 0) {
            ObjectNode tree = mapper.valueToTree(roomInfo);
            int length = old.getLength(), width = old.getWidth();
            for (int i = 0; i < oldTurns; i++) {
                rotatePointsClockwise(tree.get("mechanics"), length);
                int swap = length;
                length = width;
                width = swap;
            }
            roomInfo = mapper.treeToValue(tree, DungeonRoomInfo.class);
        }

        clearOutsideShape(capture, roomInfo.getShape());

        legacyDir.mkdirs();
        try (OutputStream out = new GZIPOutputStream(new FileOutputStream(new File(legacyDir, roomInfo.getUuid() + ".schem")))) {
            out.write(roomInfo.getSchematic());
        }

        for (int y = 66; y < 77; y++) {
            for (int z = 0; z < old.getLength(); z++) {
                for (int x = 0; x < old.getWidth(); x++) {
                    if (!inEntranceBand(x, z)) continue;
                    BlockState state = markers.getBlock(x, y, z);
                    if (isEntranceMarker(state)) capture.setBlock(x, y, z, state);
                }
            }
        }

        int[][] oldBlocks = roomInfo.getBlocks();
        int[][] blocks = new int[oldBlocks.length][oldBlocks[0].length];
        roomInfo.setPalette(new ArrayList<>());
        for (int z = 0; z < oldBlocks.length; z++) {
            for (int x = 0; x < oldBlocks[0].length; x++) {
                blocks[z][x] = oldBlocks[z][x] == -1 || x >= capture.getWidth() || z >= capture.getLength() ? -1
                        : roomInfo.getPaletteIndex(capture.getBlock(x, 70, z));
            }
        }
        roomInfo.setBlocks(blocks);
        roomInfo.setSchematic(capture.write());

        outDir.mkdirs();
        try (OutputStream out = new GZIPOutputStream(new FileOutputStream(new File(outDir, roomInfo.getUuid() + ".roomdata.cbor")))) {
            mapper.writeValue(out, roomInfo);
        }
        return null;
    }
}
