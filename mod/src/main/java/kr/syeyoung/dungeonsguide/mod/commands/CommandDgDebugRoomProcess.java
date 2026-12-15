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

package kr.syeyoung.dungeonsguide.mod.commands;

import com.fasterxml.jackson.dataformat.cbor.databind.CBORMapper;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DgRun;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.SpongeSchematic;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicData;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoomInfoRegistry;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.function.FailableRunnable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class CommandDgDebugRoomProcess {
    private static final Executor processor = Executors
            .newSingleThreadExecutor(new ThreadFactoryBuilder()
                    .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
                    .setNameFormat("DG-Room-Process-%d").build());

    private static void runInBackground(String name, FailableRunnable<Exception> runnable) {
        processor.execute(() -> {
            try {
                runnable.run();
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §f" + name + " done"));
            } catch (Exception e) {
                e.printStackTrace();
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §c" + name + " failed: " + e));
            }
        });
    }

    @DGCommand("dgdebug roomprocess transferschematic")
    public void transferSchematic() {
        transferSchematic(true);
    }

    @DGCommand("dgdebug roomprocess transferschematic {ignoreAir}")
    public void transferSchematic(boolean ignoreAir) {
        FeatureRegistry.ADVANCED_ROOMEDIT.overwrite(ignoreAir);
        ChatTransmitter.sendDebugChat("TRANSFERRED SCHEMATIC");
    }

    @DGCommand("dgdebug roomprocess removedoors")
    public void removeDoors() {
        runInBackground("removedoors", () -> {
            File fileRoot = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File dir = new File(fileRoot, "grouped2");
            File outdir = new File(fileRoot, "grouped3");
            Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);
            while (fileIter.hasNext()) {
                try {
                    File f = fileIter.next();
                    DgRun run = DgRun.read(f);
                    removeDoors(run.getSchematic(), run.getShape());
                    run.write(new File(outdir, f.getName()));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    @DGCommand("dgdebug roomprocess removedoors {file}")
    public void removeDoorsSchematic(@CommandParam(value = "file", stringType = CommandParam.EnumStringType.GREEDY) String file) {
        runInBackground("removedoors " + file, () -> {
            File fileRoot = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File dir = new File(fileRoot, "schematics");
            File outdir = new File(fileRoot, "schematics");
            File f = new File(dir, file);
            SpongeSchematic schematic;
            try (InputStream in = new GZIPInputStream(new FileInputStream(f))) {
                schematic = SpongeSchematic.read(in.readAllBytes());
            }
            removeDoors(schematic, 1);
            try (OutputStream out = new GZIPOutputStream(new FileOutputStream(new File(outdir, "fixed-" + f.getName())))) {
                out.write(schematic.write());
            }
        });
    }

    private static boolean isDoorFill(BlockState state) {
        return state.is(Blocks.AIR) || state.is(Blocks.COAL_BLOCK) || state.is(Blocks.DYED_TERRACOTTA.red());
    }

    private static void removeDoors(SpongeSchematic schematic, int shape) {
        int len = schematic.getLength();
        int wid = schematic.getWidth();
        for (int x = 0; x <= 11; x ++) {
            for (int z = 0; z <= 11; z++) {
                if ((x % 2 == 1) == (z % 2 == 1)) continue;
                int rx = x * 16;
                int rz = z * 16;
                if (rx >= wid+6) continue;
                if (rz >= len+6) continue;
                if (x % 2 == 1) {
                    if (z == 0) {
                    } else if ((shape >>(((z/2)-1) *4 +(x/2)) & 0x1) > 0 &&
                            (shape >>(((z/2)) *4 +(x/2)) & 0x1) > 0) {
                        continue;
                    }
                } else {
                    if (x == 0) {
                    } else if ((shape >>((z/2) *4 +(x/2) - 1) & 0x1) > 0 &&
                            (shape >>((z/2) *4 +(x/2)) & 0x1) > 0) {
                        continue;
                    }
                }

                int f1 = 13;
                for (int rrx = rx-1; rrx <= rx + 1; rrx ++) {
                    for (int rrz = rz - 1; rrz <= rz +1; rrz ++) {
                        for (int y = 69; y <= 72; y++) {
                            if (rrx >= wid) continue;
                            if (rrz >= len) continue;
                            if (rrx < 0) continue;
                            if (rrz < 0) continue;
                            if (!isDoorFill(schematic.getBlock(rrx, y, rrz))) {
                                f1 = 0;
                            }
                        }
                    }
                }
                if (f1 < 12) continue;

                if (x % 2 == 1) {
                    for (int rrx = rx-2; rrx <= rx + 2; rrx ++) {
                        for (int rrz = rz - 3; rrz <= rz +3; rrz ++) {
                            for (int y = 66; y <= 73; y++) {
                                if (rrx >= wid) continue;
                                if (rrz >= len) continue;
                                if (rrx < 0) continue;
                                if (rrz < 0) continue;
                                if (Math.abs(rrx - rx) == 2 || y >= 72 || y < 69) {
                                    schematic.setBlock(rrx, y, rrz, Blocks.NETHER_QUARTZ_ORE.defaultBlockState());
                                }
                                if (Math.abs(rrz - rz) <= 1 && Math.abs(rrx - rx) <= 1 && (y >= 69 && y <= 72)) {
                                    schematic.setBlock(rrx, y, rrz, Blocks.SPONGE.defaultBlockState());
                                }
                            }
                        }
                    }
                } else {
                    for (int rrx = rx-3; rrx <= rx + 3; rrx ++) {
                        for (int rrz = rz - 2; rrz <= rz +2; rrz ++) {
                            for (int y = 66; y <= 73; y++) {
                                if (rrx >= wid) continue;
                                if (rrz >= len) continue;
                                if (rrx < 0) continue;
                                if (rrz < 0) continue;
                                if (Math.abs(rrz - rz) == 2 || y >= 72 || y < 69) {
                                    schematic.setBlock(rrx, y, rrz, Blocks.NETHER_QUARTZ_ORE.defaultBlockState());
                                }
                                if (Math.abs(rrz - rz) <= 1 && Math.abs(rrx - rx) <= 1 && (y >= 69 && y <= 72)) {
                                    schematic.setBlock(rrx, y, rrz, Blocks.WET_SPONGE.defaultBlockState());
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @DGCommand("dgdebug roomprocess dedupe")
    public void dedupe() {
        runInBackground("dedupe", () -> {
            File fileRoot = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File dir = new File(fileRoot, "grouped");
            File outdir = new File(fileRoot, "grouped2");
            Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);
            while (fileIter.hasNext()) {
                try {
                    File f = fileIter.next();
                    DgRun run = DgRun.read(f);

                    List<DgRun.BlockUpdate> blockUpdates = new ArrayList<>();
                    Set<String> updated = new HashSet<>();
                    for (DgRun.BlockUpdate blockUpdate : run.getBlockUpdates()) {
                        List<DgRun.BlockUpdate.BlockUpdateData> realUpdatedBlocks = new ArrayList<>();
                        for (DgRun.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
                            int x = updatedBlock.getPos().getX() - run.getMinX();
                            int y = updatedBlock.getPos().getY();
                            int z = updatedBlock.getPos().getZ() - run.getMinZ();
                            Block block = updatedBlock.getBlock().getBlock();
                            if (updated.contains(x+":"+y+":"+z+":"+block)) continue;
                            updated.add(x+":"+y+":"+z+":"+block);
                            realUpdatedBlocks.add(updatedBlock);
                        }
                        if (!realUpdatedBlocks.isEmpty()) {
                            blockUpdates.add(new DgRun.BlockUpdate(realUpdatedBlocks, blockUpdate.getTime()));
                        }
                    }
                    run.setBlockUpdates(blockUpdates);

                    run.write(new File(outdir, f.getName()));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    @DGCommand("dgdebug roomprocess sortunknowns")
    public void sortUnknowns() {
        runInBackground("sortunknowns", () -> {
            File fileRoot = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File dir = new File(fileRoot, "compressed");
            File outdir = new File(fileRoot, "unk_grouped");
            Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);
            while (fileIter.hasNext()) {
                try {
                    File f = fileIter.next();
                    if (!f.getParentFile().getName().startsWith("The")) continue;
                    DgRun run = DgRun.read(f);
                    if (run.getUuid() == null) continue;
                    if (!run.getUuid().toString().equalsIgnoreCase(run.getName())) continue;
                    System.out.println("Processing: " + f.getCanonicalPath());

                    int color = run.getColor();
                    int size = run.getShape();
                    if (size != 1) continue;

                    String group;
                    if (color == 18) {
                        group = "blood";
                    } else if (color == 30) {
                        group = "entrance";
                    } else if (color == 74) {
                        group = "miniboss";
                    } else if (color == 63) {
                        SpongeSchematic schematic = run.getSchematic();
                        int air = 0;
                        for (int i = 1; i <= 31; i++) {
                            air += unknownDoorScore(schematic.getBlock(1, 70, i));
                            air += unknownDoorScore(schematic.getBlock(31, 70, i));
                            air += unknownDoorScore(schematic.getBlock(i, 70, 1));
                            air += unknownDoorScore(schematic.getBlock(i, 70, 31));
                        }
                        group = air == 3 ? "rare" : "uhhwaht";
                    } else {
                        group = "uhhwaht";
                    }

                    File target = new File(outdir, group + "/" + run.getDungeon());
                    target.mkdirs();
                    Files.copy(f.toPath(), new File(target, f.getName()).toPath());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private static int unknownDoorScore(BlockState state) {
        if (state.is(Blocks.AIR)) return 1;
        if (state.is(Blocks.COAL_BLOCK)) return 3;
        return 0;
    }

    private static boolean isSecretBlock(BlockState state) {
        return state.is(Blocks.REDSTONE_BLOCK) || state.is(Blocks.CHEST) || state.is(Blocks.LEVER) || state.is(Blocks.TRIPWIRE)
                || state.is(Blocks.TRIPWIRE_HOOK) || state.is(Blocks.STONE_BUTTON) || state.is(Blocks.TRAPPED_CHEST);
    }

    // takes about 7 to 9 minutes
    @DGCommand("dgdebug roomprocess group")
    public void group() {
        Map<UUID, int[]> roomSizes = new HashMap<>();
        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
            if (dungeonRoomInfo.getBlocks() == null) continue;
            roomSizes.put(dungeonRoomInfo.getUuid(), new int[] {dungeonRoomInfo.getBlocks().length, dungeonRoomInfo.getBlocks()[0].length});
        }

        runInBackground("group", () -> {
            File fileRoot = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File dir = new File(fileRoot, "compressed");
            File outdir = new File(fileRoot, "grouped");
            Iterator<File> fileIter = FileUtils.iterateFiles(dir, new String[] {"dgrun"}, true);
            Map<String, DgRun> roomMapping = new HashMap<>();
            while (fileIter.hasNext()) {
                try {
                    File f = fileIter.next();
                    DgRun run = DgRun.read(f);
                    System.out.println("Processing: " + f.getCanonicalPath());
                    if (run.getUuid() == null) continue;
                    if (run.getUuid().toString().equalsIgnoreCase(run.getName())) continue;

                    SpongeSchematic schematic = run.getSchematic();
                    int wid = schematic.getWidth();
                    int len = schematic.getLength();

                    List<DgRun.BlockUpdate> blockUpdates = new ArrayList<>();
                    Set<String> updated = new HashSet<>();
                    for (DgRun.BlockUpdate blockUpdate : run.getBlockUpdates()) {
                        List<DgRun.BlockUpdate.BlockUpdateData> realUpdatedBlocks = new ArrayList<>();
                        int batchSize = blockUpdate.getUpdatedBlocks().size();
                        for (DgRun.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
                            int x = updatedBlock.getPos().getX() - run.getMinX();
                            int y = updatedBlock.getPos().getY();
                            int z = updatedBlock.getPos().getZ() - run.getMinZ();
                            BlockState state = updatedBlock.getBlock();
                            Block block = state.getBlock();

                            int index = x + (y * len + z) * wid;
                            if (index >= wid * schematic.getHeight() * len) continue;
                            if (index < 0) continue;
                            if (block == schematic.getBlock(x, y, z).getBlock()) continue;
                            if (updated.contains(x+":"+y+":"+z+":"+block)) continue;
                            if (state.is(Blocks.AIR) && batchSize < 3) continue;
                            if (state.is(Blocks.AIR) && batchSize > 800) continue;
                            if (state.is(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE)) continue;
                            if (x == 0 || z == 0 && (y < 66 || y > 73)) continue;
                            if (x >= wid || z >= len) continue;
                            if (state.is(Blocks.BRICKS)) continue;
                            if (state.is(Blocks.ICE)) continue;
                            updated.add(x+":"+y+":"+z+":"+block);
                            realUpdatedBlocks.add(updatedBlock);

                            if (isSecretBlock(state)) {
                                schematic.setBlock(x, y, z, state);
                            }
                        }
                        if (!realUpdatedBlocks.isEmpty()) {
                            blockUpdates.add(new DgRun.BlockUpdate(realUpdatedBlocks, blockUpdate.getTime()));
                        }
                    }
                    run.setBlockUpdates(blockUpdates);

                    String key = run.getUuid().toString();
                    if (!roomMapping.containsKey(key)) {
                        roomMapping.put(key, run);
                        continue;
                    }

                    DgRun originalRun = roomMapping.get(key);
                    int originalRot = originalRun.getRot();
                    int thisRot = run.getRot();
                    SpongeSchematic originalSchematic = originalRun.getSchematic();
                    int[] roomSize = roomSizes.get(run.getUuid());
                    if (roomSize == null) continue;

                    for (DgRun.BlockUpdate blockUpdate : blockUpdates) {
                        List<DgRun.BlockUpdate.BlockUpdateData> transformedUpdatedBlocks = new ArrayList<>();
                        for (DgRun.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
                            int x = updatedBlock.getPos().getX();
                            int y = updatedBlock.getPos().getY();
                            int z = updatedBlock.getPos().getZ();
                            BlockState state = updatedBlock.getBlock();

                            x -= run.getMinX();
                            z -= run.getMinZ();
                            for (int i = 0; i < (thisRot - originalRot) + 4; i++) {
                                int tempX = x;
                                x = -z;
                                z = tempX;
                                if (i % 2 == 0) {
                                    x += roomSize[1] - 1; // + Z
                                } else {
                                    x += roomSize[0] - 1; // + X
                                }
                            }
                            x += originalRun.getMinX();
                            z += originalRun.getMinZ();

                            transformedUpdatedBlocks.add(new DgRun.BlockUpdate.BlockUpdateData(new BlockPos(x, y, z), state));
                            if (isSecretBlock(state)) {
                                int relX = x - originalRun.getMinX();
                                int relZ = z - originalRun.getMinZ();
                                if (relX < 0 || relZ < 0 || y < 0 || relX >= wid || relZ >= len || y >= 256) continue;
                                originalSchematic.setBlock(relX, y, relZ, state);
                            }
                        }
                        originalRun.getBlockUpdates().add(new DgRun.BlockUpdate(transformedUpdatedBlocks, blockUpdate.getTime()));
                    }

                    if (originalRot != thisRot) continue;
                    for (int x = 0; x <= 11; x ++) {
                        for (int z = 0; z <= 11; z++) {
                            if ((x % 2 == 1) == (z % 2 == 1)) continue;
                            int rx = x * 16;
                            int rz = z * 16;
                            if (rx >= wid+6) continue;
                            if (rz >= len+6) continue;

                            int f1 = 0, s1 = 0, mismatch = 0;
                            for (int rrx = rx-1; rrx <= rx + 1; rrx ++) {
                                for (int rrz = rz - 1; rrz <= rz +1; rrz ++) {
                                    for (int y = 69; y <= 72; y++) {
                                        if (rrx >= wid) continue;
                                        if (rrz >= len) continue;
                                        if (rrx < 0) continue;
                                        if (rrz < 0) continue;
                                        BlockState mine = schematic.getBlock(rrx, y, rrz);
                                        BlockState original = originalSchematic.getBlock(rrx, y, rrz);
                                        if (isDoorFill(mine)) f1++;
                                        if (isDoorFill(original)) s1++;
                                        if (mine.getBlock() != original.getBlock()) mismatch++;
                                    }
                                }
                            }
                            if (mismatch == 0) continue;
                            if (f1 <= s1) continue;

                            for (int rrx = rx-3; rrx <= rx + 3; rrx ++) {
                                for (int rrz = rz - 3; rrz <= rz +3; rrz ++) {
                                    for (int y = 66; y <= 73; y++) {
                                        if (rrx >= wid) continue;
                                        if (rrz >= len) continue;
                                        if (rrx < 0) continue;
                                        if (rrz < 0) continue;
                                        originalSchematic.setBlock(rrx, y, rrz, schematic.getBlock(rrx, y, rrz));
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            for (Map.Entry<String, DgRun> entry : roomMapping.entrySet()) {
                entry.getValue().write(new File(outdir, entry.getKey() + ":" + entry.getValue().getName() + ".dgrun"));
            }
        });
    }

    @DGCommand("dgdebug roomprocess unmarkusermade")
    public void unmarkUserMade() {
        runInBackground("unmarkusermade", () -> {
            File fileRoot = DungeonsGuide.getDungeonsGuide().getConfigDir();
            File dir = new File(fileRoot, "processorinput");
            File outsecret = new File(fileRoot, "processoroutsecret");
            CBORMapper cborMapper = new CBORMapper();
            for (File f : dir.listFiles()) {
                if (!f.getName().endsWith(".roomdata.cbor")) {
                    continue;
                }

                try {
                    DungeonRoomInfo dri = cborMapper.readValue(f, DungeonRoomInfo.class);
                    dri.setUserMade(false);
                    cborMapper.writeValue(new File(outsecret, dri.getUuid().toString() + ".roomdata.cbor"), dri);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private static OffsetPoint headSecretPoint(DungeonMechanicData value) {
        if (value instanceof DungeonSecretEssenceState.DungeonSecretEssenceData data) return data.getSecretPoint();
        if (value instanceof DungeonRedstoneKeyState.DungeonRedstoneKeyData data) return data.getSecretPoint();
        if (value instanceof DungeonWizardCrystalState.DungeonWizardCrystalData data) return data.getSecretPoint();
        return null;
    }

    private static CompoundTag blockEntityAt(DungeonRoomInfo dungeonRoomInfo, OffsetPoint offsetPoint) {
        SpongeSchematic schematic = dungeonRoomInfo.getSpongeSchematic();
        int[] offset = schematic.getOffset();
        int[] pos = {offsetPoint.getX() - offset[0], offsetPoint.getY() - offset[1], offsetPoint.getZ() - offset[2]};
        for (Tag tag : schematic.getBlockEntities()) {
            CompoundTag blockEntity = (CompoundTag) tag;
            if (Arrays.equals(blockEntity.getIntArray("Pos").orElse(null), pos)) return blockEntity;
        }
        return null;
    }

    private static void textureHead(DungeonRoomInfo dungeonRoomInfo, OffsetPoint offsetPoint, CompoundTag headData) {
        if (headData == null) return;
        CompoundTag existing = blockEntityAt(dungeonRoomInfo, offsetPoint);
        if (existing != null && existing.getStringOr("Id", "").equals("minecraft:skull")) return;

        SpongeSchematic schematic = dungeonRoomInfo.getSpongeSchematic();
        if (existing != null) schematic.getBlockEntities().remove(existing);
        int[] offset = schematic.getOffset();
        CompoundTag blockEntity = new CompoundTag();
        blockEntity.putIntArray("Pos", new int[] {offsetPoint.getX() - offset[0], offsetPoint.getY() - offset[1], offsetPoint.getZ() - offset[2]});
        blockEntity.putString("Id", "minecraft:skull");
        blockEntity.put("Data", headData.copy());
        schematic.getBlockEntities().add(blockEntity);
        dungeonRoomInfo.setBlock(offsetPoint, dungeonRoomInfo.getBlock(offsetPoint, 0));
        System.out.println("textured head "+offsetPoint+" on "+dungeonRoomInfo.getName());
    }

    // the side where both chests have air in front; null if that isn't exactly one side
    private static Direction doubleChestFacing(DungeonRoomInfo dungeonRoomInfo, OffsetPoint offsetPoint, OffsetPoint offsetPoint2) {
        Direction axis = offsetPoint.getZ() == offsetPoint2.getZ() ? Direction.EAST : Direction.SOUTH;
        Direction found = null;
        for (Direction side : new Direction[] {axis.getClockWise(), axis.getCounterClockWise()}) {
            if (!dungeonRoomInfo.getBlock(offsetPoint.getX() + side.getStepX(), offsetPoint.getY(), offsetPoint.getZ() + side.getStepZ(), 0).isAir()) continue;
            if (!dungeonRoomInfo.getBlock(offsetPoint2.getX() + side.getStepX(), offsetPoint2.getY(), offsetPoint2.getZ() + side.getStepZ(), 0).isAir()) continue;
            if (found != null) return null;
            found = side;
        }
        return found;
    }

    @DGCommand("dgdebug roomprocess placesecretblocks")
    public void placeSecretBlocks() {
        Map<Class<?>, CompoundTag> headData = new HashMap<>();
        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
            if (!dungeonRoomInfo.hasSchematic()) continue;
            for (DungeonMechanicData value : dungeonRoomInfo.getMechanics().values()) {
                OffsetPoint offsetPoint = headSecretPoint(value);
                if (offsetPoint == null || headData.containsKey(value.getClass())) continue;
                if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) continue;
                CompoundTag blockEntity = blockEntityAt(dungeonRoomInfo, offsetPoint);
                if (blockEntity == null || !blockEntity.getStringOr("Id", "").equals("minecraft:skull")) continue;
                headData.put(value.getClass(), blockEntity.getCompoundOrEmpty("Data"));
            }
        }

        for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
            if (!dungeonRoomInfo.hasSchematic()) {
                System.out.println("world null for " + dungeonRoomInfo.getName());
                continue;
            }
            for (DungeonMechanicData value : dungeonRoomInfo.getMechanics().values()) {
                if (value instanceof DungeonSecretEssenceState.DungeonSecretEssenceData) {
                    OffsetPoint offsetPoint = ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint();
                    if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) {
                        System.out.println("setblock "+offsetPoint+" to skul on "+dungeonRoomInfo.getName());
                        dungeonRoomInfo.setBlock(offsetPoint, Blocks.PLAYER_HEAD.defaultBlockState());
                    }
                    textureHead(dungeonRoomInfo, offsetPoint, headData.get(value.getClass()));
                } else if (value instanceof DungeonRedstoneKeyState.DungeonRedstoneKeyData) {
                    OffsetPoint offsetPoint = ((DungeonRedstoneKeyState.DungeonRedstoneKeyData) value).getSecretPoint();
                    if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) {
                        System.out.println("setblock "+offsetPoint+" to skul on "+dungeonRoomInfo.getName());
                        dungeonRoomInfo.setBlock(offsetPoint, Blocks.PLAYER_HEAD.defaultBlockState());
                    }
                    textureHead(dungeonRoomInfo, offsetPoint, headData.get(value.getClass()));
                } else if (value instanceof DungeonWizardCrystalState.DungeonWizardCrystalData) {
                    OffsetPoint offsetPoint = ((DungeonWizardCrystalState.DungeonWizardCrystalData) value).getSecretPoint();
                        if (!(dungeonRoomInfo.getBlock(offsetPoint, 0).getBlock() instanceof AbstractSkullBlock)) {
                            System.out.println("setblock "+offsetPoint+" to skul on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.PLAYER_HEAD.defaultBlockState());
                        }
                    textureHead(dungeonRoomInfo, offsetPoint, headData.get(value.getClass()));
                } else if (value instanceof DungeonSecretChestState.DungeonSecretChestData) {
                    OffsetPoint offsetPoint = ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint();
                        if (!dungeonRoomInfo.getBlock(offsetPoint, 0).is(Blocks.CHEST)) {
                            System.out.println("setblock "+offsetPoint+" to chest on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.CHEST.defaultBlockState());
                        }
                } else if (value instanceof DungeonOnewayLeverState.DungeonOnewayLeverData) {
                    OffsetPoint offsetPoint = ((DungeonOnewayLeverState.DungeonOnewayLeverData) value).getLeverPoint();
                        if (!dungeonRoomInfo.getBlock(offsetPoint, 0).is(Blocks.LEVER)) {
                            System.out.println("setblock "+offsetPoint+" to lever on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.CEILING).setValue(LeverBlock.FACING, Direction.WEST));
                        }
                } else if (value instanceof DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) {
                    OffsetPoint offsetPoint = ((DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) value).getSecretPoint();
                    OffsetPoint offsetPoint2 = ((DungeonSecretDoubleChestState.DungeonSecretDoubleChestData) value).getSecretPoint2();
                    BlockState chest = Blocks.CHEST.defaultBlockState();
                    BlockState chest2 = Blocks.CHEST.defaultBlockState();
                    Direction facing = doubleChestFacing(dungeonRoomInfo, offsetPoint, offsetPoint2);
                    if (facing != null) {
                        boolean firstIsLeft = offsetPoint.getX() + facing.getClockWise().getStepX() == offsetPoint2.getX()
                                && offsetPoint.getZ() + facing.getClockWise().getStepZ() == offsetPoint2.getZ();
                        chest = chest.setValue(ChestBlock.FACING, facing).setValue(ChestBlock.TYPE, firstIsLeft ? ChestType.LEFT : ChestType.RIGHT);
                        chest2 = chest2.setValue(ChestBlock.FACING, facing).setValue(ChestBlock.TYPE, firstIsLeft ? ChestType.RIGHT : ChestType.LEFT);
                    }
                        if (!dungeonRoomInfo.getBlock(offsetPoint, 0).is(Blocks.CHEST)) {
                            System.out.println("setblock "+offsetPoint+" to chest on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint, chest);
                        }
                        if (!dungeonRoomInfo.getBlock(offsetPoint2, 0).is(Blocks.CHEST)) {
                            System.out.println("setblock "+offsetPoint2+" to chest on "+dungeonRoomInfo.getName());
                            dungeonRoomInfo.setBlock(offsetPoint2, chest2);
                        }
                }
            }
        }
    }

    @DGCommand("dgdebug roomprocess unmatchsecrets")
    public void unmatchSecrets() {
        runInBackground("unmatchsecrets", () -> {
            File fileroot = new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "processorinput");
            CBORMapper cborMapper = new CBORMapper();
            for (File f : fileroot.listFiles()) {
                if (!f.getName().endsWith(".roomdata.cbor")) {
                    continue;
                }
                try {
                    DungeonRoomInfo dri = cborMapper.readValue(f, DungeonRoomInfo.class);
                    System.out.println("Starting at " + dri.getName() + " - " + dri.getUuid());
                    for (Map.Entry<String, DungeonMechanicData> value2 : dri.getMechanics().entrySet()) {
                        DungeonMechanicData value = value2.getValue();
                        if ((value instanceof DungeonSecretEssenceState.DungeonSecretEssenceData) && ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint().getY() == 0) {
                            OffsetPoint offsetPoint = ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint();
                            if (dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                System.out.println("Fixing " + value2.getKey() + " - as secret " + value.getClass().getSimpleName() + " - at " + ((DungeonSecretEssenceState.DungeonSecretEssenceData) value).getSecretPoint());
                            }
                        } else  if ((value instanceof DungeonSecretChestState.DungeonSecretChestData) && ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint().getY() == 0) {
                            OffsetPoint offsetPoint = ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint();
                            if (dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                System.out.println("Fixing " + value2.getKey() + " - as secret " + value.getClass().getSimpleName() + " - at " + ((DungeonSecretChestState.DungeonSecretChestData) value).getSecretPoint());
                            }
                        } else if (value instanceof DungeonOnewayDoorState.DungeonOnewayDoorData) {
                            for (OffsetPoint offsetPoint : ((DungeonOnewayDoorState.DungeonOnewayDoorData) value).getSecretPoint().getOffsetPointList()) {
                                if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                    dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                    System.out.println("Fixing " + value2.getKey() + " - o-door - at " + offsetPoint);
                                }
                            }
                        } else if (value instanceof DungeonDoorState.DungeonDoorData) {
                            for (OffsetPoint offsetPoint : ((DungeonDoorState.DungeonDoorData) value).getSecretPoint().getOffsetPointList()) {
                                if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                    dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                    System.out.println("Fixing " + value2.getKey() + " - door - at " + offsetPoint);
                                }
                            }
                        } else if (value instanceof DungeonBreakableWallState.DungeonBreakableWallData) {
                            for (OffsetPoint offsetPoint : ((DungeonBreakableWallState.DungeonBreakableWallData) value).getSecretPoint().getOffsetPointList()) {
                                if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                    dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                    System.out.println("Fixing " + value2.getKey() + " - wall - at " + offsetPoint);
                                }
                            }
                        } else if (value instanceof DungeonTombState.DungeonTombData) {
                            for (OffsetPoint offsetPoint : ((DungeonTombState.DungeonTombData) value).getSecretPoint().getOffsetPointList()) {
                                if (offsetPoint.getY() == 0 && dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] != -1) {
                                    dri.getBlocks()[offsetPoint.getZ()][offsetPoint.getX()] = -1;
                                    System.out.println("Fixing " + value2.getKey() + " - crypt - at " + offsetPoint);
                                }
                            }
                        }
                    }
                    cborMapper.writeValue(f, dri);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }
}
