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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.panes;

import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.SpongeSchematic;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoomInfoRegistry;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.ProcessorFactory;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

public class GeneralEditPane extends AnnotatedImportOnlyWidget {
    private final DungeonRoom dungeonRoom;

    @Bind(variableName = "uuid")
    public final BindableAttribute<String> uuid = new BindableAttribute<>(String.class);
    @Bind(variableName = "name")
    public final BindableAttribute<String> name = new BindableAttribute<>(String.class);
    @Bind(variableName = "secrets")
    public final BindableAttribute<String> secrets = new BindableAttribute<>(String.class);

    @Bind(variableName = "shape")
    public final BindableAttribute<String> shape = new BindableAttribute<>(String.class);
    @Bind(variableName = "rotation")
    public final BindableAttribute<String> rotation = new BindableAttribute<>(String.class);
    @Bind(variableName = "shape2")
    public final BindableAttribute<String> shape2 = new BindableAttribute<>(String.class);

    @Bind(variableName = "roomProcessor")
    public final BindableAttribute<String> roomProcessor = new BindableAttribute<>(String.class);

    @Bind(variableName = "save")
    public final BindableAttribute<String> save = new BindableAttribute<>(String.class);

    private final List<String> processors;

    public GeneralEditPane(final DungeonRoom dungeonRoom) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/general.gui"));
        this.dungeonRoom = dungeonRoom;

        uuid.setValue(dungeonRoom.getDungeonRoomInfo().getUuid().toString());

        name.setValue(dungeonRoom.getDungeonRoomInfo().getName());
        name.addOnUpdate((old, neu) -> dungeonRoom.getDungeonRoomInfo().setName(neu));

        secrets.setValue(String.valueOf(dungeonRoom.getDungeonRoomInfo().getTotalSecrets()));
        secrets.addOnUpdate((old, neu) -> {
            try {
                dungeonRoom.getDungeonRoomInfo().setTotalSecrets(Integer.parseInt(neu));
            } catch (Exception e) {}
        });

        shape.setValue(dungeonRoom.getDungeonRoomInfo().getShape()+"");
        rotation.setValue(dungeonRoom.getRoomMatcher().getRotation()+"");
        shape2.setValue(dungeonRoom.getRoomBounds().getShape()+"");

        processors = new ArrayList<String>(ProcessorFactory.getProcessors());
        roomProcessor.setValue(dungeonRoom.getDungeonRoomInfo().getProcessorId());
        roomProcessor.addOnUpdate((old, neu) -> {
            dungeonRoom.getDungeonRoomInfo().setProcessorId(neu);
            dungeonRoom.updateRoomProcessor();
        });

        save.setValue(dungeonRoom.getDungeonRoomInfo().isRegistered() ? "hide" : "show");
    }

    @On(functionName = "incSecrets")
    public void incSecrets() {
        secrets.setValue(String.valueOf(dungeonRoom.getDungeonRoomInfo().getTotalSecrets() + (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }

    @On(functionName = "decSecrets")
    public void decSecrets() {
        secrets.setValue(String.valueOf(dungeonRoom.getDungeonRoomInfo().getTotalSecrets() - (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }

    @On(functionName = "prevProcessor")
    public void prevProcessor() {
        roomProcessor.setValue(processors.get((processors.indexOf(roomProcessor.getValue()) + processors.size() - 1) % processors.size()));
    }

    @On(functionName = "nextProcessor")
    public void nextProcessor() {
        roomProcessor.setValue(processors.get((processors.indexOf(roomProcessor.getValue()) + 1) % processors.size()));
    }

    @On(functionName = "end")
    public void end() {
        EditingContext.endEditingSession();
    }

    @On(functionName = "schematic")
    public void schematic() {
        try {
            SpongeSchematic schematic = createSchematic();

            File f=new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "schematics/"+
                    dungeonRoom.getDungeonRoomInfo().getName()+"-"+dungeonRoom.getDungeonRoomInfo().getUuid().toString()+"-"+ UUID.randomUUID()+".schem");
            f.getParentFile().mkdirs();
            try (OutputStream out = new GZIPOutputStream(new FileOutputStream(f))) {
                out.write(schematic.write());
            }

            ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §fSaved to "+f.getName()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @On(functionName = "save")
    public void saveRoomData() {
        DungeonRoomInfoRegistry.register(dungeonRoom.getDungeonRoomInfo());
        save.setValue("hide");
    }

    private SpongeSchematic createSchematic() {
        ClientLevel level = Minecraft.getInstance().level;
        BlockPos min = dungeonRoom.getRoomBounds().getMin();
        int width = dungeonRoom.getRoomBounds().getMax().getX() - min.getX() + 1;
        int length = dungeonRoom.getRoomBounds().getMax().getZ() - min.getZ() + 1;
        SpongeSchematic schematic = new SpongeSchematic(width, 256, length, new int[]{0, -70, 0});
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 256; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    boolean acc = dungeonRoom.getRoomBounds().canAccessRelative(x, z);
                    schematic.setBlock(x, y, z, acc ? level.getBlockState(pos.set(min.getX() + x, y, min.getZ() + z)) : Blocks.AIR.defaultBlockState());
                }
            }
        }

        for (int cz = min.getZ() >> 4; cz <= (min.getZ() + length - 1) >> 4; cz++) {
            for (int cx = min.getX() >> 4; cx <= (min.getX() + width - 1) >> 4; cx++) {
                for (BlockEntity blockEntity : level.getChunk(cx, cz).getBlockEntities().values()) {
                    BlockPos at = blockEntity.getBlockPos();
                    int x = at.getX() - min.getX(), z = at.getZ() - min.getZ();
                    if (x < 0 || z < 0 || x >= width || z >= length || at.getY() < 0 || at.getY() >= 256) continue;
                    CompoundTag wrapper = new CompoundTag();
                    wrapper.putIntArray("Pos", new int[]{x, at.getY(), z});
                    wrapper.putString("Id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType()).toString());
                    wrapper.put("Data", blockEntity.saveWithoutMetadata(level.registryAccess()));
                    schematic.getBlockEntities().add(wrapper);
                }
            }
        }

        AABB box = new AABB(min.getX(), 0, min.getZ(), min.getX() + width, 256, min.getZ() + length);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box, entity -> entity != Minecraft.getInstance().player)) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            entity.saveWithoutId(output);
            ListTag entityPos = new ListTag();
            entityPos.add(DoubleTag.valueOf(entity.getX() - min.getX()));
            entityPos.add(DoubleTag.valueOf(entity.getY()));
            entityPos.add(DoubleTag.valueOf(entity.getZ() - min.getZ()));
            CompoundTag wrapper = new CompoundTag();
            wrapper.put("Pos", entityPos);
            wrapper.putString("Id", EntityType.getKey(entity.getType()).toString());
            wrapper.put("Data", output.buildResult());
            schematic.getEntities().add(wrapper);
        }
        return schematic;
    }
}
