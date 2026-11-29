/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2021  cyoung06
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

import net.minecraft.core.registries.BuiltInRegistries;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicState;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.serialization.DungeonRoomInfoBlocksDeserializer;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.serialization.DungeonRoomInfoBlocksSerializer;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.serialization.DungeonRoomInfoWorldDeserializer;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.Direction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@EqualsAndHashCode
public class DungeonRoomInfo {
    public DungeonRoomInfo(@JsonProperty("shape") short shape, @JsonProperty("color") byte color) {
        this.uuid = UUID.randomUUID();
        this.name = this.uuid.toString();
        this.shape = shape;
        this.color = color;
    }

    private transient boolean registered;

    private boolean isUserMade = false;

    private short shape;
    private byte color;

    private int formatVersion = 1;
    private List<String> palette;

    @JsonDeserialize(using = DungeonRoomInfoBlocksDeserializer.class)
    @JsonSerialize(using = DungeonRoomInfoBlocksSerializer.class)
    private int[][] blocks;

    private UUID uuid;
    private String name;

    private String processorId = "default";

    @JsonTypeInfo(use= JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = OffsetPoint.class, names = {"OffsetPoint", "kr.syeyoung.dungeonsguide.dungeon.data.OffsetPoint"}),
            @JsonSubTypes.Type(value = OffsetPointSet.class, names = {"OffsetPointSet", "kr.syeyoung.dungeonsguide.dungeon.data.OffsetPointSet"})
    })
    private Map<String, Object> properties = new HashMap<>();

    @JsonTypeInfo(use= JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = DungeonArrowTrapState.DungeonArrowTrapData.class, name = "trap_arrow"),
            @JsonSubTypes.Type(value = DungeonCrusherTrapState.DungeonCrusherTrapData.class, name = "trap_crusher"),
            @JsonSubTypes.Type(value = DungeonFakeChestTrapState.DungeonFakeChestTrapData.class, name = "trap_fakechest"),
            @JsonSubTypes.Type(value = DungeonFireTrapState.DungeonFireTrapData.class, name = "trap_fire"),
            @JsonSubTypes.Type(value = DungeonFloorTrapState.DungeonFloorTrapData.class, name = "trap_floor"),
            @JsonSubTypes.Type(value = DungeonTripwireTrapState.DungeonTripwireTrapData.class, name = "trap_tripwire"),

            @JsonSubTypes.Type(value = DungeonSecretBatState.DungeonSecretBatData.class, name = "secret_bat"),
            @JsonSubTypes.Type(value = DungeonSecretChestState.DungeonSecretChestData.class, name = "secret_chest"),
            @JsonSubTypes.Type(value = DungeonSecretDoubleChestState.DungeonSecretDoubleChestData.class, name = "secret_doublechest"),
            @JsonSubTypes.Type(value = DungeonSecretEssenceState.DungeonSecretEssenceData.class, name = "secret_essence"),
            @JsonSubTypes.Type(value = DungeonSecretItemDropState.DungeonSecretItemDropData.class, name = "secret_itemdrop"),

            @JsonSubTypes.Type(value = DungeonFairySoulState.DungeonFairySoulData.class, name = "fairy_soul"),


            @JsonSubTypes.Type(value = DungeonDoorState.DungeonDoorData.class, name = "door_reversible"),
            @JsonSubTypes.Type(value = DungeonOnewayDoorState.DungeonOnewayDoorData.class, name = "door_irreversible"),
            @JsonSubTypes.Type(value = DungeonLeverState.DungeonLeverData.class, name = "lever_reversible"),
            @JsonSubTypes.Type(value = DungeonOnewayLeverState.DungeonOnewayLeverData.class, name = "lever_irreversible"),
            @JsonSubTypes.Type(value = DungeonRedstoneKeyState.DungeonRedstoneKeyData.class, name = "redstone_key"),
            @JsonSubTypes.Type(value = DungeonRedstoneKeySlotState.DungeonRedstoneKeySlotData.class, name = "redstone_key_slot"),
            @JsonSubTypes.Type(value = DungeonPressurePlateState.DungeonPressurePlateData.class, name = "pressure_plate"),

            @JsonSubTypes.Type(value = DungeonBreakableWallState.DungeonBreakableWallData.class, name = "superboom_wall"),
            @JsonSubTypes.Type(value = DungeonTombState.DungeonTombData.class, name = "crypt"),

            @JsonSubTypes.Type(value = DungeonDummyState.DungeonDummyData.class, name = "dummy"),
            @JsonSubTypes.Type(value = DungeonJournalState.DungeonJournalData.class, name = "journal"),
            @JsonSubTypes.Type(value = DungeonNPCState.DungeonNPCData.class, name = "npc"),

            @JsonSubTypes.Type(value = DungeonRoomDoor2State.DungeonRoomDoor2Data.class, name = "entrance_exit"),

            @JsonSubTypes.Type(value = DungeonMushroomState.DungeonMushroomData.class, name = "special_mushroom"),
            @JsonSubTypes.Type(value = DungeonWizardState.DungeonWizardData.class, name = "npc_wizard"),
            @JsonSubTypes.Type(value = DungeonWizardCrystalState.DungeonWizardCrystalData.class, name = "special_wizard_crystal"),
    })
    private Map<String, DungeonMechanicData> mechanics = new HashMap<>();
    private int totalSecrets = -1;

    // format 1 only, read by dgdebug convertroomdata
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonDeserialize(using = DungeonRoomInfoWorldDeserializer.class)
    private char[] world;
    private int width, length;

    private byte[] schematic;
    @JsonIgnore
    private transient SpongeSchematic spongeSchematic;
    @JsonIgnore
    private transient boolean schematicEdited;

    public void setSchematic(byte[] schematic) {
        this.schematic = schematic;
        try {
            this.spongeSchematic = schematic == null ? null : SpongeSchematic.read(schematic);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        this.schematicEdited = false;
    }

    public byte[] getSchematic() {
        if (schematicEdited && spongeSchematic != null) {
            try {
                schematic = spongeSchematic.write();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            schematicEdited = false;
        }
        return schematic;
    }

    public void setSize(int width, int length, int height) {
        this.width = width;
        this.length = length;
        this.spongeSchematic = new SpongeSchematic(width, 256, length, new int[] {0, -70, 0});
        this.schematicEdited = true;
    }

    @JsonIgnore
    private transient BlockState[] paletteStates;

    private BlockState[] getPaletteStates() {
        if (formatVersion != 2) throw new IllegalStateException("Room data " + uuid + " is still 1.8.9 data, run dgdebug convertroomdata");
        if (paletteStates == null || paletteStates.length != palette.size()) {
            BlockState[] states = new BlockState[palette.size()];
            for (int i = 0; i < states.length; i++) {
                try {
                    states[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, palette.get(i), false).blockState();
                } catch (Exception e) {
                    throw new IllegalArgumentException("Bad block state " + palette.get(i), e);
                }
            }
            paletteStates = states;
        }
        return paletteStates;
    }

    public int getPaletteIndex(BlockState blockState) {
        if (palette == null) palette = new ArrayList<>();
        String serialized = BlockStateParser.serialize(blockState);
        int index = palette.indexOf(serialized);
        if (index == -1) {
            palette.add(serialized);
            index = palette.size() - 1;
        }
        return index;
    }

    public BlockState getPaletteState(int index) {
        return index == -1 ? null : getPaletteStates()[index];
    }

    public void setBlock(OffsetPoint offsetPoint, BlockState iBlockState) {
        int[] offset = spongeSchematic.getOffset();
        spongeSchematic.setBlock(offsetPoint.getX() - offset[0], offsetPoint.getY() - offset[1], offsetPoint.getZ() - offset[2], iBlockState);
        schematicEdited = true;
    }

    public BlockState getBlock(OffsetPoint offsetPoint, int rot) {
        return getBlock(offsetPoint.getX(), offsetPoint.getY(), offsetPoint.getZ(), rot);
    }

    private static EnumProperty<Direction> directionProperty(BlockState blockState) {
        for (Property<?> property : blockState.getProperties()) {
            if (property instanceof EnumProperty<?> enumProperty && enumProperty.getValueClass() == Direction.class)
                return (EnumProperty<Direction>) enumProperty;
        }
        return null;
    }

    public BlockState getBlock(int x, int y, int z, int rot) {
        if (y < -70 || y >= 186) return Blocks.BEDROCK.defaultBlockState();
        if (x <= 0 || x >= width) return Blocks.BEDROCK.defaultBlockState();
        if (z <= 0 || z >= length) return Blocks.BEDROCK.defaultBlockState();

        if (spongeSchematic == null) throw new IllegalStateException("Room data " + uuid + " has no schematic, run dgdebug convertroomdata");
        int[] offset = spongeSchematic.getOffset();
        BlockState blockState = spongeSchematic.getBlock(x - offset[0], y - offset[1], z - offset[2]);
        if (rot != 0) {
            EnumProperty<Direction> directions = directionProperty(blockState);

            if (directions != null) {
                Direction enumFacing = blockState.getValue(directions);
                if (!(enumFacing == Direction.UP || enumFacing == Direction.DOWN)) {
                    for (int i = 0; i < 4 - rot; i++)
                        enumFacing = enumFacing.getClockWise();
                    blockState = blockState.setValue(directions, enumFacing);
                }
            }
        }




        return blockState == null ? Blocks.AIR.defaultBlockState() : blockState;
    }
    public boolean hasSchematic() {
        return spongeSchematic != null;
    }
}
