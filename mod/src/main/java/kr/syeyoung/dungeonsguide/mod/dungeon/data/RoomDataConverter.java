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

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.BlockStateData;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickPriority;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.WallSkullBlock;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class RoomDataConverter {
    private static final int FLATTENING_DATA_VERSION = 1451;

    @SuppressWarnings("unchecked")
    public static BlockState[] buildLegacyTable() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        BlockState[] table = new BlockState[4096];
        for (int legacy = 0; legacy < 4096; legacy++) {
            Dynamic<Tag> flattened = (Dynamic<Tag>) BlockStateData.getTag(legacy);
            Dynamic<Tag> upgraded = DataFixers.getDataFixer().update(References.BLOCK_STATE, flattened, FLATTENING_DATA_VERSION, current);
            table[legacy] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) upgraded.getValue());
        }
        for (int meta = 0; meta < 16; meta++) {
            table[144 << 4 | meta] = switch (meta & 7) {
                case 2 -> Blocks.SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.NORTH);
                case 3 -> Blocks.SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.SOUTH);
                case 4 -> Blocks.SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.WEST);
                case 5 -> Blocks.SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.EAST);
                default -> Blocks.SKELETON_SKULL.defaultBlockState();
            };
        }
        return table;
    }

    public static void writeTable(BlockState[] table, File file) throws IOException {
        JsonArray entries = new JsonArray();
        for (int legacy = 0; legacy < table.length; legacy++) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", legacy >> 4);
            entry.addProperty("meta", legacy & 15);
            entry.addProperty("state", BlockStateParser.serialize(table[legacy]));
            entries.add(entry);
        }
        file.getParentFile().mkdirs();
        Files.writeString(file.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(entries), StandardCharsets.UTF_8);
    }

    public static void convert(DungeonRoomInfo dungeonRoomInfo, BlockState[] table) {
        if (dungeonRoomInfo.getFormatVersion() != 1) return;

        List<String> palette = new ArrayList<>();
        Map<BlockState, Integer> indices = new HashMap<>();

        char[] world = dungeonRoomInfo.getWorld();
        if (world != null) {
            int width = dungeonRoomInfo.getWidth(), length = dungeonRoomInfo.getLength();
            dungeonRoomInfo.setSize(width, length, 256);
            SpongeSchematic spongeSchematic = dungeonRoomInfo.getSpongeSchematic();
            for (int i = 0; i < world.length; i++) {
                spongeSchematic.setBlock(i % width, i / width / length, (i / width) % length, table[world[i] & 4095]);
            }
            fixNeighbourStates(spongeSchematic);
            dungeonRoomInfo.setWorld(null);
        }

        int[][] blocks = dungeonRoomInfo.getBlocks();
        for (int[] row : blocks) {
            for (int i = 0; i < row.length; i++) {
                if (row[i] == -1) continue;
                if (row[i] == 144) {
                    row[i] = -1;
                    continue;
                }
                row[i] = paletteIndex(table[(row[i] << 4) & 4095], palette, indices);
            }
        }

        dungeonRoomInfo.setPalette(palette);
        dungeonRoomInfo.setFormatVersion(2);
    }

    private static int paletteIndex(BlockState state, List<String> palette, Map<BlockState, Integer> indices) {
        return indices.computeIfAbsent(state, s -> {
            palette.add(BlockStateParser.serialize(s));
            return palette.size() - 1;
        });
    }

    private static final Direction[] UPDATE_SHAPE_ORDER = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP};

    private static void fixNeighbourStates(SpongeSchematic schematic) {
        int width = schematic.getWidth(), height = schematic.getHeight(), length = schematic.getLength();

        for (int y = 0; y < height - 1; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    BlockState lower = schematic.getBlock(x, y, z);
                    if (!(lower.getBlock() instanceof DoorBlock) || lower.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.LOWER) continue;
                    BlockState upper = schematic.getBlock(x, y + 1, z);
                    if (!upper.is(lower.getBlock()) || upper.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.UPPER) continue;
                    lower = lower.setValue(BlockStateProperties.DOOR_HINGE, upper.getValue(BlockStateProperties.DOOR_HINGE))
                            .setValue(BlockStateProperties.POWERED, upper.getValue(BlockStateProperties.POWERED));
                    schematic.setBlock(x, y, z, lower);
                    schematic.setBlock(x, y + 1, z, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
                }
            }
        }

        for (int y = 0; y < height; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    BlockState chest = schematic.getBlock(x, y, z);
                    if (!(chest.getBlock() instanceof ChestBlock) || chest.getValue(ChestBlock.TYPE) != ChestType.SINGLE) continue;
                    Direction facing = chest.getValue(ChestBlock.FACING);
                    Direction toPartner = facing.getClockWise();
                    int px = x + toPartner.getStepX(), pz = z + toPartner.getStepZ();
                    if (px < 0 || px >= width || pz < 0 || pz >= length) continue;
                    BlockState partner = schematic.getBlock(px, y, pz);
                    if (!partner.is(chest.getBlock()) || partner.getValue(ChestBlock.TYPE) != ChestType.SINGLE || partner.getValue(ChestBlock.FACING) != facing) continue;
                    schematic.setBlock(x, y, z, chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
                    schematic.setBlock(px, y, pz, partner.setValue(ChestBlock.TYPE, ChestType.RIGHT));
                }
            }
        }

        SchematicLevel level = new SchematicLevel(schematic);
        RandomSource random = RandomSource.create(0);
        Map<BlockPos, BlockState> updated = new HashMap<>();
        Set<String> unsupported = new TreeSet<>();
        BlockPos.MutableBlockPos neighbourPos = new BlockPos.MutableBlockPos();
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, width - 1, height - 1, length - 1)) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock) continue;
            BlockState newState = state;
            try {
                for (Direction direction : UPDATE_SHAPE_ORDER) {
                    neighbourPos.setWithOffset(pos, direction);
                    newState = newState.updateShape(level, level, pos, direction, neighbourPos, level.getBlockState(neighbourPos), random);
                }
            } catch (UnsupportedOperationException e) {
                unsupported.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
                continue;
            }
            if (newState != state && newState.is(state.getBlock())) updated.put(pos.immutable(), newState);
        }
        updated.forEach((pos, state) -> schematic.setBlock(pos.getX(), pos.getY(), pos.getZ(), state));
        if (!unsupported.isEmpty()) System.out.println("Kept states of " + unsupported + ", their update needs more than the schematic has");
    }

    private static class SchematicLevel implements LevelReader, ScheduledTickAccess {
        private final SpongeSchematic schematic;

        SchematicLevel(SpongeSchematic schematic) {
            this.schematic = schematic;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (pos.getX() < 0 || pos.getX() >= schematic.getWidth() || pos.getY() < 0 || pos.getY() >= schematic.getHeight()
                    || pos.getZ() < 0 || pos.getZ() >= schematic.getLength()) return Blocks.AIR.defaultBlockState();
            return schematic.getBlock(pos.getX(), pos.getY(), pos.getZ());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getMinY() {
            return 0;
        }

        @Override
        public int getHeight() {
            return schematic.getHeight();
        }

        @Override
        public <T> ScheduledTick<T> createTick(BlockPos pos, T type, int tickDelay, TickPriority priority) {
            return new ScheduledTick<>(type, pos, tickDelay, priority, 0);
        }

        @Override
        public <T> ScheduledTick<T> createTick(BlockPos pos, T type, int tickDelay) {
            return createTick(pos, type, tickDelay, TickPriority.NORMAL);
        }

        @Override
        public LevelTickAccess<Block> getBlockTicks() {
            return BlackholeTickAccess.emptyLevelList();
        }

        @Override
        public LevelTickAccess<Fluid> getFluidTicks() {
            return BlackholeTickAccess.emptyLevelList();
        }

        @Override
        public @Nullable ChunkAccess getChunk(int chunkX, int chunkZ, ChunkStatus targetStatus, boolean loadOrGenerate) {
            return null;
        }

        @Override
        public boolean hasChunk(int chunkX, int chunkZ) {
            return false;
        }

        @Override
        public int getHeight(Heightmap.Types type, int x, int z) {
            return 0;
        }

        @Override
        public int getSkyDarken() {
            return 0;
        }

        @Override
        public BiomeManager getBiomeManager() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Holder<Biome> getUncachedNoiseBiome(int quartX, int quartY, int quartZ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isClientSide() {
            return false;
        }

        @Override
        public int getSeaLevel() {
            return 0;
        }

        @Override
        public DimensionType dimensionType() {
            throw new UnsupportedOperationException();
        }

        @Override
        public RegistryAccess registryAccess() {
            throw new UnsupportedOperationException();
        }

        @Override
        public FeatureFlagSet enabledFeatures() {
            throw new UnsupportedOperationException();
        }

        @Override
        public EnvironmentAttributeReader environmentAttributes() {
            throw new UnsupportedOperationException();
        }

        @Override
        public LevelLightEngine getLightEngine() {
            throw new UnsupportedOperationException();
        }

        @Override
        public WorldBorder getWorldBorder() {
            throw new UnsupportedOperationException();
        }

        @Override
        public @Nullable BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return null;
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB testArea) {
            return List.of();
        }
    }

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
                    if (b != null && LegacyBlock.legacyId(b) == LegacyBlock.legacyId(roomInfo.getPaletteState(data))) continue;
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
