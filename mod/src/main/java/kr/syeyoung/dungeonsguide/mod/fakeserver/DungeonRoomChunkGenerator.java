/*
 *     Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 *     Copyright (C) 2026  cyoung06 (syeyoung)
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as published
 *     by the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.mod.fakeserver;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.SpongeSchematic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.storage.TagValueInput;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class DungeonRoomChunkGenerator extends ChunkGenerator {
    public static final MapCodec<DungeonRoomChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            Codec.BYTE_BUFFER.fieldOf("schematic").forGetter(generator -> ByteBuffer.wrap(generator.schematicBytes))
    ).apply(i, i.stable((biomeSource, schematic) -> {
        byte[] bytes = new byte[schematic.remaining()];
        schematic.duplicate().get(bytes);
        return new DungeonRoomChunkGenerator(biomeSource, bytes);
    })));

    private final byte[] schematicBytes;
    private final SpongeSchematic schematic;

    public DungeonRoomChunkGenerator(BiomeSource biomeSource, byte[] schematicBytes) {
        super(biomeSource, biome -> BiomeGenerationSettings.EMPTY);
        this.schematicBytes = schematicBytes;
        try {
            this.schematic = SpongeSchematic.read(schematicBytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structureSets, RandomState randomState, long levelSeed) {
        return ChunkGeneratorStructureState.createForFlat(randomState, levelSeed, biomeSource, Stream.<Holder<StructureSet>>empty());
    }

    private BlockState blockAt(int x, int y, int z) {
        if (x < 1 || z < 1 || y < 0 || x >= schematic.getWidth() || y >= schematic.getHeight() || z >= schematic.getLength()) return Blocks.AIR.defaultBlockState();
        return schematic.getBlock(x, y, z);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess centerChunk) {
        ChunkPos chunkPos = centerChunk.getPos();
        BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
        Heightmap oceanFloor = centerChunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = centerChunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);

        for (int y = centerChunk.getMinY(); y <= centerChunk.getMaxY(); y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = blockAt(chunkPos.getMinBlockX() + x, y, chunkPos.getMinBlockZ() + z);
                    if (state.isAir()) continue;
                    centerChunk.setBlockState(blockPos.set(chunkPos.getMinBlockX() + x, y, chunkPos.getMinBlockZ() + z), state);
                    oceanFloor.update(x, y, z, state);
                    worldSurface.update(x, y, z, state);
                }
            }
        }

        for (Tag tag : schematic.getBlockEntities()) {
            CompoundTag wrapper = (CompoundTag) tag;
            int[] at = wrapper.getIntArray("Pos").orElse(null);
            if (at == null || at[0] == 0 || at[2] == 0) continue;
            if (at[0] >> 4 != chunkPos.x() || at[2] >> 4 != chunkPos.z()) continue;
            CompoundTag blockEntity = wrapper.getCompoundOrEmpty("Data").copy();
            blockEntity.putString("id", wrapper.getStringOr("Id", ""));
            blockEntity.putInt("x", at[0]);
            blockEntity.putInt("y", at[1]);
            blockEntity.putInt("z", at[2]);
            centerChunk.setBlockEntityNbt(blockEntity);
        }

        return CompletableFuture.completedFuture(centerChunk);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion worldGenRegion) {
        ChunkPos center = worldGenRegion.getCenter();
        for (Tag tag : schematic.getEntities()) {
            CompoundTag wrapper = (CompoundTag) tag;
            ListTag at = wrapper.getListOrEmpty("Pos");
            double x = at.getDoubleOr(0, 0), y = at.getDoubleOr(1, 0), z = at.getDoubleOr(2, 0);
            if (x < 1 || z < 1) continue;
            if (Mth.floor(x) >> 4 != center.x() || Mth.floor(z) >> 4 != center.z()) continue;
            Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.tryParse(wrapper.getStringOr("Id", "")));
            if (type.isEmpty()) continue;
            EntityType.create(type.get(), TagValueInput.create(ProblemReporter.DISCARDING, worldGenRegion.registryAccess(), wrapper.getCompoundOrEmpty("Data")), worldGenRegion.getLevel(), EntitySpawnReason.CHUNK_GENERATION)
                    .ifPresent(entity -> {
                        entity.setPos(x, y, z);
                        worldGenRegion.addFreshEntity(entity);
                    });
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heightAccessor, RandomState randomState) {
        for (int y = heightAccessor.getMaxY(); y >= heightAccessor.getMinY(); y--) {
            if (type.isOpaque().test(blockAt(x, y, z))) return y + 1;
        }
        return heightAccessor.getMinY();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heightAccessor, RandomState randomState) {
        BlockState[] column = new BlockState[heightAccessor.getHeight()];
        for (int i = 0; i < column.length; i++) {
            column[i] = blockAt(x, heightAccessor.getMinY() + i, z);
        }
        return new NoiseColumn(heightAccessor.getMinY(), column);
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState randomState, ChunkAccess protoChunk) {
    }

    @Override
    public void addDebugScreenInfo(List<String> result, RandomState randomState, BlockPos feetPos) {
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public int getSeaLevel() {
        return -63;
    }
}
