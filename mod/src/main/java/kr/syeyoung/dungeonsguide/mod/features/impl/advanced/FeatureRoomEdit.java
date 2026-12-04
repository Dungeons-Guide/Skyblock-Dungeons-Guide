/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2024  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.features.impl.advanced;

import com.mojang.blaze3d.platform.InputConstants;
// import com.google.common.collect.Sets;
// import com.google.gson.Gson;
// import com.google.gson.JsonArray;
// import com.google.gson.JsonElement;
// import com.google.gson.JsonObject;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
// import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
// import kr.syeyoung.dungeonsguide.launcher.Main;
// import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
// import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.config.types.TCKeybind;
// import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonContext;
// import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonMapLayout;
// import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonRoomScaffoldParser;
// import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
// import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoomInfoRegistry;
import kr.syeyoung.dungeonsguide.mod.events.annotations.DGEventHandler;
// import kr.syeyoung.dungeonsguide.mod.events.impl.DGTickEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.KeyBindPressedEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
// import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDungeonRooms;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
// import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
// import lombok.Getter;
// import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
// import net.minecraft.block.properties.PropertyDirection;
// import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
// import net.minecraft.client.multiplayer.WorldClient;
// import net.minecraft.client.renderer.BlockRendererDispatcher;
// import net.minecraft.client.renderer.GlStateManager;
// import net.minecraft.client.renderer.Tessellator;
// import net.minecraft.client.renderer.WorldRenderer;
// import net.minecraft.client.renderer.texture.TextureMap;
// import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
// import net.minecraft.world.entity.Entity;
// import net.minecraft.world.level.block.Blocks;
// import net.minecraft.world.item.Items;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.nbt.NbtIo;
// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.server.MinecraftServer;
// import net.minecraft.core.BlockPos;
// import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
// import net.minecraft.world.World;
// import net.minecraft.world.level.GameType;
// import net.minecraft.world.WorldType;
// import net.minecraft.world.level.chunk.LevelChunk;
// import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
// import net.minecraft.world.storage.ISaveFormat;
// import net.minecraftforge.client.event.RenderWorldLastEvent;
// import net.minecraftforge.event.world.WorldEvent;
// import org.apache.commons.io.IOUtils;
import org.lwjgl.glfw.GLFW;

// import java.awt.*;
// import java.io.ByteArrayInputStream;
// import java.io.File;
// import java.io.FileInputStream;
// import java.io.IOException;
// import java.nio.file.Files;
// import java.nio.file.Path;
// import java.nio.file.Paths;
import java.util.*;
import java.util.List;
// import java.util.stream.Collectors;

public class FeatureRoomEdit  extends SimpleFeature {
    public FeatureRoomEdit() {
        super("Debug", "Room Edit", "Allow editing dungeon rooms\n\nWarning: using this feature can break or freeze your Minecraft\nThis is for DEVELOPERS WHO KNOW WHAT THEY ARE DOING only", "advanced.roomedit", false);

        addParameter("key", new FeatureParameter<InputConstants.Key>("key", "Key", "Press to edit room", InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R), TCKeybind.INSTANCE));
    }

    // TODO: loading a room, .dgrun or .schematic into a local single-player world and the block update overlay use the 1.8.9 integrated server and chunk storage APIs (no 26.1 way chosen yet), and the BlockUpdate type of the excluded FeatureCollectDungeonRooms

    @Override
    public void setupConfigureWidget(List<Widget> widgets) {
        super.setupConfigureWidget(widgets);
        widgets.add(new RoomConfiguration());
    }

//    public void overwrite(boolean ignoreAir) {
//        if (!flag) return;
//        if (schematic == null) return;

//        DungeonContext context = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
//        DungeonRoom dungeonRoom = context.getScaffoldParser().getDungeonRoomList().get(0);
//        DungeonRoomInfo info = dungeonRoom.getDungeonRoomInfo();

//        OffsetPoint offsetPoint = new OffsetPoint(dungeonRoom, new BlockPos(0,0,0));

//        CompoundTag compound = schematic;
//        int w = compound.getShort("Width");
//        int l = compound.getShort("Length");
//        if (dungeonRoom.getRoomMatcher().getRotation() % 2 == 1) {
//            int temp = l;
//            l = w;
//            w = temp;
//        }
//        if (!info.hasSchematic())
//            info.setSize(w,l,256);

//        byte[] blocks = compound.getByteArray("Blocks");
//        byte[] meta = compound.getByteArray("Data");
//        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
//        for (int x = 1; x < compound.getShort("Width"); x++) {
//            for (int y = 0; y < compound.getShort("Height"); y++) {
//                for (int z = 1; z < compound.getShort("Length"); z++) {
//                    int index = x + (y * compound.getShort("Length") + z) * compound.getShort("Width");
//                    mpos.set(x,y,z);
//                    offsetPoint.setPosInWorld(dungeonRoom, mpos);

//                    Block b = Block.getBlockById(blocks[index] & 0xFF);
//                    Optional<PropertyDirection> propertyDirection = b.getDefaultState().getPropertyNames().stream()
//                            .filter(a -> a instanceof PropertyDirection)
//                            .map(PropertyDirection.class::cast).findFirst();

//                    if (!dungeonRoom.getRoomBounds().canAccessRelative(x,z)) {
//                        continue;
//                    }


//                    BlockState blockState = b.getStateFromMeta(meta[index] & 0xFF);
//                    if (propertyDirection.isPresent()) {
//                        Direction enumFacing = blockState.getValue(propertyDirection.get());
//                        if (!(enumFacing == Direction.UP || enumFacing == Direction.DOWN)) {
//                            for (int i = 0; i < dungeonRoom.getRoomMatcher().getRotation(); i++)
//                                enumFacing = enumFacing.rotateY();
//                            blockState = blockState.withProperty(propertyDirection.get(), enumFacing);
//                        }
//                    }

//                    if ((blocks[index] & 0xFF) != 0 || !ignoreAir)
//                        info.setBlock(offsetPoint, blockState);
//                }
//            }
//        }
//    }

//    private void load(DungeonRoomInfo dungeonRoomInfo) {
//        if (!dungeonRoomInfo.hasSchematic()) throw new IllegalArgumentException("HAS NO SCHEMATIC!");


//        if (Minecraft.getInstance().isSingleplayer() && MinecraftServer.getServer().getFolderName().equals("dungeonsguide") && schematic != null) {
//            CompoundTag compound = schematic;
//            for (int x = 0; x < compound.getShort("Width") + 16; x+= 1) {
//                for (int y = 0; y < compound.getShort("Height"); y++) {
//                    for (int z = 0; z < compound.getShort("Length") + 16; z+=1) {
//                        BlockPos pos = new BlockPos(x, 0, z);
//                        World w = MinecraftServer.getServer().getEntityWorld();
//                        if (x % 16 == 0 && z % 16 == 0 && y == 0) {
//                            for (int i = 0; i < w.getChunkFromBlockCoords(pos).getBlockStorageArray().length; i++) {
//                                w.getChunkFromBlockCoords(pos).getBlockStorageArray()[i] = null;
//                            }
//                        }
//                        w.markBlockForUpdate(pos);
//                    }
//                }
//            }
//            onWorldUnload(null);
//        } else {
//            if (Minecraft.getInstance().level != null) {
//                boolean flag = Minecraft.getInstance().hasSingleplayerServer();
//                boolean flag1 = Minecraft.getInstance().isConnectedToRealms();
//                Minecraft.getInstance().level.sendQuittingDisconnectingPacket();
//                Minecraft.getInstance().loadWorld((WorldClient) null);
//            }


//            ISaveFormat isaveformat = Minecraft.getInstance().getSaveLoader();
//            isaveformat.flushCache();
//            isaveformat.deleteWorldDirectory("dungeonsguide");



//            WorldType.FLAT.onGUICreateWorldPress();
//            GameType.GameType worldsettings$gametype = GameType.GameType.CREATIVE;
//            GameType worldsettings = new GameType(0, worldsettings$gametype, false, false, WorldType.FLAT);
//            worldsettings.setWorldName("3;minecraft:air");
//            worldsettings.enableCommands();

//            Minecraft.getInstance().launchIntegratedServer("dungeonsguide", "dungeonsguide", worldsettings);
//        }

//        blockUpdates = new ArrayList<>();
//        try {
//            Thread.sleep(1000);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }
//        MinecraftServer.getServer().getEntityWorld().setSpawnPoint(new BlockPos(0, 100, 0));
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("doMobSpawning", "false");
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("randomTickSpeed", "0");

//        shape = dungeonRoomInfo.getShape();
//        color = dungeonRoomInfo.getColor();

//        schematic = null;
//        List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData> datas = new ArrayList<>();
//        for (int x = 1; x < dungeonRoomInfo.getWidth(); x++) {
//            for (int y = 0; y < 256; y++) {
//                for (int z = 1; z < dungeonRoomInfo.getLength(); z++) {
//                    if (!( (shape >>((z/32) *4 +(x/32)) & 0x1) > 0)) {
//                        continue;
//                    }

//                    BlockPos pos = new BlockPos(x, y, z);
//                    World w = MinecraftServer.getServer().getEntityWorld();
//                    LevelChunk c = w.getChunkFromBlockCoords(pos);
//                    w.markBlockForUpdate(pos);
//                    ExtendedBlockStorage[] storage= c.getBlockStorageArray();
//                    ExtendedBlockStorage extendedblockstorage = storage[y >> 4];

//                    BlockState block = dungeonRoomInfo.getBlock(x, y-70, z, 0);
//                    if (extendedblockstorage == null) {
//                        if (block.getBlock() == Blocks.air) {
//                            continue;
//                        }
//                        extendedblockstorage = storage[y >> 4] = new ExtendedBlockStorage(y >> 4 << 4, true);
//                    }
//                    extendedblockstorage.set(x & 0xF, y & 15, z & 0xF, block);
//                    if ((block.getBlock() == Blocks.dispenser)) {
//                        datas.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData(new BlockPos(x, y, z),  block));
//                    }
//                }
//            }
//        }
//        blockUpdates.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate(datas, System.currentTimeMillis()));
//        xWid = (dungeonRoomInfo.getWidth() + 5) / 32;
//        zWid = (dungeonRoomInfo.getLength() + 5) / 32;

//        FeatureRoomEdit.this.flag = true;
//        FeatureRoomEdit.this.setup = false;

//    }

//    private File f;
//    private void load(File f) {
//        this.f = f;

//        Gson gson = new Gson();
//        JsonObject jsonObject;
//        try {
//            jsonObject = gson.fromJson(IOUtils.toString(f.toURI()), JsonObject.class);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }

//        if (Minecraft.getInstance().isSingleplayer() && MinecraftServer.getServer().getFolderName().equals("dungeonsguide") && schematic != null) {
//            CompoundTag compound = schematic;
//            for (int x = 0; x < compound.getShort("Width") + 16; x+= 1) {
//                for (int y = 0; y < compound.getShort("Height"); y++) {
//                    for (int z = 0; z < compound.getShort("Length") + 16; z+=1) {
//                        BlockPos pos = new BlockPos(x, 0, z);
//                        World w = MinecraftServer.getServer().getEntityWorld();
//                        if (x % 16 == 0 && z % 16 == 0 && y == 0) {
//                            for (int i = 0; i < w.getChunkFromBlockCoords(pos).getBlockStorageArray().length; i++) {
//                                w.getChunkFromBlockCoords(pos).getBlockStorageArray()[i] = null;
//                            }
//                        }
//                        w.markBlockForUpdate(pos);
//                    }
//                }
//            }
//            onWorldUnload(null);
//        } else {
//            if (Minecraft.getInstance().level != null) {
//                boolean flag = Minecraft.getInstance().hasSingleplayerServer();
//                boolean flag1 = Minecraft.getInstance().isConnectedToRealms();
//                Minecraft.getInstance().level.sendQuittingDisconnectingPacket();
//                Minecraft.getInstance().loadWorld((WorldClient) null);
//            }


//            ISaveFormat isaveformat = Minecraft.getInstance().getSaveLoader();
//            isaveformat.flushCache();
//            isaveformat.deleteWorldDirectory("dungeonsguide");



//            WorldType.FLAT.onGUICreateWorldPress();
//            GameType.GameType worldsettings$gametype = GameType.GameType.CREATIVE;
//            GameType worldsettings = new GameType(0, worldsettings$gametype, false, false, WorldType.FLAT);
//            worldsettings.setWorldName("3;minecraft:air");
//            worldsettings.enableCommands();

//            Minecraft.getInstance().launchIntegratedServer("dungeonsguide", "dungeonsguide", worldsettings);
//        }
//        blockUpdates = new ArrayList<>();
//        int minX = jsonObject.get("minX").getAsInt(), minZ = jsonObject.get("minZ").getAsInt();
//        for (JsonElement updates : jsonObject.get("blockupdates").getAsJsonArray()) {
//            List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData> list = new ArrayList<>();
//            for (JsonElement updatedBlocks : updates.getAsJsonObject().get("updatedBlocks").getAsJsonArray()) {
//                JsonArray pos = updatedBlocks.getAsJsonArray();
//                BlockPos bPos = new BlockPos(pos.get(0).getAsInt()-minX, pos.get(1).getAsInt(), pos.get(2).getAsInt()-minZ);
//                String[] block = pos.get(3).getAsString().split(":");
//                Block b = Block.getBlockById(Integer.parseInt(block[0]));
//                BlockState blockState = b.getStateFromMeta(Integer.parseInt(block[1]));
//                FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData data = new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData(bPos, blockState);
//                list.add(data);
//            }
//            long time = updates.getAsJsonObject().get("time").getAsLong();

//            blockUpdates.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate(list, time));
//        }
//        try {
//            Thread.sleep(1000);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }
//        MinecraftServer.getServer().getEntityWorld().setSpawnPoint(new BlockPos(0, 100, 0));
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("doMobSpawning", "false");
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("randomTickSpeed", "0");

//        shape = jsonObject.get("shape").getAsShort();
//        color = jsonObject.get("color").getAsByte();

//        CompoundTag compound;
//        try {
//            compound = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(
//                    jsonObject.get("schematic").getAsString()
//            )));
//        } catch (IOException e) {
//            e.printStackTrace();
//            return;
//        }

//        schematic = compound;
//        byte[] blocks = compound.getByteArray("Blocks");
//        byte[] meta = compound.getByteArray("Data");
//        List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData> datas = new ArrayList<>();
//        for (int x = 0; x < compound.getShort("Width"); x++) {
//            for (int y = 0; y < compound.getShort("Height"); y++) {
//                for (int z = 0; z < compound.getShort("Length"); z++) {
//                    if (!( (shape >>((z/32) *4 +(x/32)) & 0x1) > 0)) {
//                        continue;
//                    }

//                    int index = x + (y * compound.getShort("Length") + z) * compound.getShort("Width");
//                    BlockPos pos = new BlockPos(x, y, z);
//                    World w = MinecraftServer.getServer().getEntityWorld();
//                    LevelChunk c = w.getChunkFromBlockCoords(pos);
//                    w.markBlockForUpdate(pos);
//                    ExtendedBlockStorage[] storage= c.getBlockStorageArray();
//                    ExtendedBlockStorage extendedblockstorage = storage[y >> 4];
//                    if (extendedblockstorage == null) {
//                        if ((blocks[index] & 0xFF) == 0) {
//                            continue;
//                        }
//                        extendedblockstorage = storage[y >> 4] = new ExtendedBlockStorage(y >> 4 << 4, true);
//                    }
//                    extendedblockstorage.set(x & 0xF, y & 15, z & 0xF, Block.getBlockById(blocks[index] & 0xFF).getStateFromMeta(meta[index] & 0xFF));
//                    if ((blocks[index] & 0xFF) == 23) {
//                        datas.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData(new BlockPos(x, y, z),  Blocks.dropper.getStateFromMeta(meta[index] & 0xFF)));
//                    }
//                }
//            }
//        }
//        blockUpdates.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate(datas, System.currentTimeMillis()));
//        xWid = (compound.getShort("Width") + 5) / 32;
//        zWid = (compound.getShort("Length") + 5) / 32;

//        FeatureRoomEdit.this.flag = true;
//        FeatureRoomEdit.this.setup = false;
//    }

//    private void loadSchm(File f) {
//        this.f = f;


//        if (Minecraft.getInstance().isSingleplayer() && MinecraftServer.getServer().getFolderName().equals("dungeonsguide") && schematic != null) {
//            CompoundTag compound = schematic;
//            for (int x = 0; x < compound.getShort("Width") + 16; x+= 1) {
//                for (int y = 0; y < compound.getShort("Height"); y++) {
//                    for (int z = 0; z < compound.getShort("Length") + 16; z+=1) {
//                        BlockPos pos = new BlockPos(x, 0, z);
//                        World w = MinecraftServer.getServer().getEntityWorld();
//                        if (x % 16 == 0 && z % 16 == 0 && y == 0) {
//                            for (int i = 0; i < w.getChunkFromBlockCoords(pos).getBlockStorageArray().length; i++) {
//                                w.getChunkFromBlockCoords(pos).getBlockStorageArray()[i] = null;
//                            }
//                        }
//                        w.markBlockForUpdate(pos);
//                    }
//                }
//            }
//            onWorldUnload(null);
//        } else {
//            if (Minecraft.getInstance().level != null) {
//                boolean flag = Minecraft.getInstance().hasSingleplayerServer();
//                boolean flag1 = Minecraft.getInstance().isConnectedToRealms();
//                Minecraft.getInstance().level.sendQuittingDisconnectingPacket();
//                Minecraft.getInstance().loadWorld((WorldClient) null);
//            }


//            ISaveFormat isaveformat = Minecraft.getInstance().getSaveLoader();
//            isaveformat.flushCache();
//            isaveformat.deleteWorldDirectory("dungeonsguide");



//            WorldType.FLAT.onGUICreateWorldPress();
//            GameType.GameType worldsettings$gametype = GameType.GameType.CREATIVE;
//            GameType worldsettings = new GameType(0, worldsettings$gametype, false, false, WorldType.FLAT);
//            worldsettings.setWorldName("3;minecraft:air");
//            worldsettings.enableCommands();

//            Minecraft.getInstance().launchIntegratedServer("dungeonsguide", "dungeonsguide", worldsettings);
//        }
//        blockUpdates = new ArrayList<>();
//        try {
//            Thread.sleep(1000);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }
//        MinecraftServer.getServer().getEntityWorld().setSpawnPoint(new BlockPos(0, 100, 0));
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("doMobSpawning", "false");
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
//        MinecraftServer.getServer().getEntityWorld().getGameRules().setOrCreateGameRule("randomTickSpeed", "0");

//        shape = 1;
//        color = 63;

//        CompoundTag compound;
//        try (FileInputStream fis = new FileInputStream(f)){
//            compound =  NbtIo.readCompressed(fis);
//        } catch (IOException e) {
//            e.printStackTrace();
//            return;
//        }

//        schematic = compound;
//        byte[] blocks = compound.getByteArray("Blocks");
//        byte[] meta = compound.getByteArray("Data");
//        List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData> datas = new ArrayList<>();
//        for (int x = 0; x < compound.getShort("Width"); x++) {
//            for (int y = 0; y < compound.getShort("Height"); y++) {
//                for (int z = 0; z < compound.getShort("Length"); z++) {
//                    if (!( (shape >>((z/32) *4 +(x/32)) & 0x1) > 0)) {
//                        continue;
//                    }

//                    int index = x + (y * compound.getShort("Length") + z) * compound.getShort("Width");
//                    BlockPos pos = new BlockPos(x, y, z);
//                    World w = MinecraftServer.getServer().getEntityWorld();
//                    LevelChunk c = w.getChunkFromBlockCoords(pos);
//                    w.markBlockForUpdate(pos);
//                    ExtendedBlockStorage[] storage= c.getBlockStorageArray();
//                    ExtendedBlockStorage extendedblockstorage = storage[y >> 4];
//                    if (extendedblockstorage == null) {
//                        if ((blocks[index] & 0xFF) == 0) {
//                            continue;
//                        }
//                        extendedblockstorage = storage[y >> 4] = new ExtendedBlockStorage(y >> 4 << 4, true);
//                    }
//                    extendedblockstorage.set(x & 0xF, y & 15, z & 0xF, Block.getBlockById(blocks[index] & 0xFF).getStateFromMeta(meta[index] & 0xFF));
//                    if ((blocks[index] & 0xFF) == 23) {
//                        datas.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData(new BlockPos(x, y, z),  Blocks.dropper.getStateFromMeta(meta[index] & 0xFF)));
//                    }
//                }
//            }
//        }
//        blockUpdates.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate(datas, System.currentTimeMillis()));
//        xWid = (compound.getShort("Width") + 5) / 32;
//        zWid = (compound.getShort("Length") + 5) / 32;

//        FeatureRoomEdit.this.flag = true;
//        FeatureRoomEdit.this.setup = false;
//    }


    public class RoomConfiguration extends AnnotatedImportOnlyWidget {

        @Bind(
                variableName = "rooms"
        )
        public final BindableAttribute rooms = new BindableAttribute(WidgetList.class);

        private List<FeatureRoomEdit.RoomSwitch> switches;
        public RoomConfiguration() {
            super(Identifier.parse("dungeonsguide:gui/features/roomedit/roomconfiguration.gui"));


            rooms.setValue(switches = buildRooms());
        }

        public List<FeatureRoomEdit.RoomSwitch> buildRooms() {
            List<FeatureRoomEdit.RoomSwitch> switches1 = new LinkedList<>();
            for (DungeonRoomInfo dungeonRoomInfo : DungeonRoomInfoRegistry.getRegistered()) {
                FeatureRoomEdit.RoomSwitch roomSwitch = new FeatureRoomEdit.RoomSwitch(dungeonRoomInfo);
                switches1.add(roomSwitch);
            }
            return switches1;
        }

        @On(functionName = "next")
        public void next() {
            // TODO: loads the room into a local single-player world through the 1.8.9 integrated server and chunk storage APIs; no 26.1 way to create and fill that world yet

//            try {
//                List<Path> files = Files.list(Paths.get(f.getParent()))
//                        .sorted()
//                        .collect(Collectors.toList());
//                System.out.println(files);
//                int nextFile = files.indexOf(Paths.get(f.toURI())) + 1;
//                ChatTransmitter.sendDebugChat("Loading " + files.get(nextFile));
//                load(new File(files.get(nextFile).toUri()));
//            } catch (IOException e) {
//                throw new RuntimeException(e);
//            }
        }

        @On(functionName = "reload")
        public void reload() {
            // TODO: loads the room into a local single-player world through the 1.8.9 integrated server and chunk storage APIs; no 26.1 way to create and fill that world yet
//            setup = false;
        }

        @On(functionName = "prev")
        public void prev() {
            // TODO: loads the room into a local single-player world through the 1.8.9 integrated server and chunk storage APIs; no 26.1 way to create and fill that world yet

//            try {
//                List<Path> files = Files.list(Paths.get(f.getParent()))
//                        .sorted()
//                        .collect(Collectors.toList());
//                System.out.println(files);
//                int nextFile = files.indexOf(Paths.get(f.toURI())) - 1;
//                ChatTransmitter.sendDebugChat("Loading " + files.get(nextFile));
//                load(new File(files.get(nextFile).toUri()));
//            } catch (IOException e) {
//                throw new RuntimeException(e);
//            }
        }

        @On(functionName = "loadschematic")
        public  void loadSchematic() {
            // TODO: loads the room into a local single-player world through the 1.8.9 integrated server and chunk storage APIs; no 26.1 way to create and fill that world yet. Also picks the file with an AWT FileDialog, and loadSchm reads the 1.8.9 MCEdit format (numeric block ids and meta) instead of the Sponge v3 .schem that Save Schematic writes (D161, SpongeSchematic.read)
//            Frame parent = new Frame();
//            FileDialog dialog = new FileDialog(parent, "Choose a Schematic file", FileDialog.LOAD);
//            dialog.setDirectory(Main.getConfigDir().getAbsolutePath());

//            dialog.setFilenameFilter((dir, name) -> name.endsWith(".schematic")); //osx
//            dialog.setFile("*.schematic"); // windows

//            dialog.setVisible(true);

//            File[] chosen = dialog.getFiles();

//            parent.dispose();
//            dialog.dispose();
//            if (chosen.length == 0) return;
//            File f = chosen[0];
//            try {
//                loadSchm(f);
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
        }
        @On(functionName = "loaddgrun")
        public void loadDGRun() {
            // TODO: loads the room into a local single-player world through the 1.8.9 integrated server and chunk storage APIs; no 26.1 way to create and fill that world yet. Also picks the file with an AWT FileDialog


//            Frame parent = new Frame();
//            FileDialog dialog = new FileDialog(parent, "Choose a DG Run file", FileDialog.LOAD);
//            dialog.setDirectory(Main.getConfigDir().getAbsolutePath());

//            dialog.setFilenameFilter((dir, name) -> name.endsWith(".dgrun")); //osx
//            dialog.setFile("*.dgrun"); // windows

//            dialog.setVisible(true);

//            File[] chosen = dialog.getFiles();

//            parent.dispose();
//            dialog.dispose();
//            if (chosen.length == 0) return;
//            File f = chosen[0];
//            try {
//                load(f);
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
        }
    }
//    private boolean flag;
//    private short shape;
//    private byte color;
//    private int xWid, zWid;
//    private boolean setup = false;
//    private CompoundTag schematic;

//    @Getter
//    private List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate> blockUpdates;

    @DGEventHandler
    public void onKey(KeyBindPressedEvent event) {
        if (event.getKey().getValue() == GLFW.GLFW_KEY_F10) {
            Minecraft.getInstance().setScreen(new GuiScreenAdapter(new RoomConfiguration()));
        }
    }
//    @DGEventHandler()
//    public void showBlockUpdates(RenderWorldLastEvent event) {
//        if (blockUpdates != null) {
//            GlStateManager.enableDepth();
//            GlStateManager.enableCull();
//            for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate blockUpdate : blockUpdates) {
//                for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
//                    if (Minecraft.getInstance().player.getDistanceSq(updatedBlock.getPos()) > 100)
//                        RenderUtils.highlightBlock(updatedBlock.getPos(), new Color(0x33FFFF00, true), event.partialTicks, false);
//                    int meta1 = updatedBlock.getBlock().getBlock().getMetaFromState(updatedBlock.getBlock());
//                    Block block1 = updatedBlock.getBlock().getBlock();
//                    BlockState blockstate2 = Minecraft.getInstance().level.getBlockState(updatedBlock.getPos());
//                    int meta2 = blockstate2.getBlock().getMetaFromState(blockstate2);
//                    Block block2 = blockstate2.getBlock();
//                    if (block1 == block2 && meta2 == meta1)
//                        continue;

////                    GlStateManager.enableCull();
//                    if (updatedBlock.getBlock().getBlock() != Blocks.air && updatedBlock.getBlock().getBlock() != Blocks.barrier) {
//                        Minecraft.getInstance().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
//                        float partialTicks = event.partialTicks;
//                        Entity viewing_from = Minecraft.getInstance().getCameraEntity();

//                        double x_fix = viewing_from.lastTickPosX + ((viewing_from.posX - viewing_from.lastTickPosX) * partialTicks);
//                        double y_fix = viewing_from.lastTickPosY + ((viewing_from.posY - viewing_from.lastTickPosY) * partialTicks);
//                        double z_fix = viewing_from.lastTickPosZ + ((viewing_from.posZ - viewing_from.lastTickPosZ) * partialTicks);

//                        GlStateManager.pushMatrix();
//                        GlStateManager.translate(-x_fix, -y_fix, -z_fix);
//                        GlStateManager.disableLighting();
//                        GlStateManager.enableAlpha();
////                        GlStateManager.disableDepth();
////                        GlStateManager.depthMask(false);
//                        GlStateManager.enableBlend();

//                        Tessellator tessellator = Tessellator.getInstance();
//                        WorldRenderer vertexBuffer = tessellator.getWorldRenderer();
//                        vertexBuffer.begin(7, DefaultVertexFormats.BLOCK);
//                        BlockRendererDispatcher blockrendererdispatcher = Minecraft.getInstance().getBlockRenderer();
////                        GlStateManager.color(1.0f,1.0f,1.0f,0.1f);
//                        blockrendererdispatcher.getBlockModelRenderer().renderModel(Minecraft.getInstance().level,
//                                blockrendererdispatcher.getBlockModelShapes().getModelForState(updatedBlock.getBlock()),
//                                updatedBlock.getBlock(), updatedBlock.getPos(), vertexBuffer, false);
//                        tessellator.draw();

//                        GlStateManager.enableLighting();
//                        GlStateManager.popMatrix();
//                    } else {
//                        RenderUtils.highlightBlock(updatedBlock.getPos(),
//                                updatedBlock.getBlock().getBlock() == Blocks.air ? new Color(0x50FF00FF, true)
//                                :  new Color(0x500000FF, true), event.partialTicks, true);
//                    }
//                }
//            }
//        }
//    }

//    @DGEventHandler(triggerOutOfSkyblock = true)
//    public void onWorldLoad(DGTickEvent event) {
//        if (flag && !setup) {
//            setup = true;
//            System.out.println(Minecraft.getInstance().level);
//            Minecraft.getInstance().player.setPosition(0, 70, 0);
//            Minecraft.getInstance().player.inventory.mainInventory[0] = new ItemStack(Items.stick);

//            DungeonContext fakeContext = new DungeonContext("TEST DG", Minecraft.getInstance().level);
//            DungeonsGuide.getDungeonsGuide().getDungeonFacade().setContext(fakeContext);
//            DungeonsGuide.getDungeonsGuide().getSkyblockStatus().setForceIsOnDungeon2(true);
//            DungeonMapLayout dungeonMapLayout = new DungeonMapLayout(
//                    new Dimension(16, 16),
//                    5,
//                    new Point(0,0),
//                    new BlockPos(0,70,0)
//            );
//            DungeonRoomScaffoldParser scaffoldParser1 = new DungeonRoomScaffoldParser(dungeonMapLayout, fakeContext);
//            fakeContext.setScaffoldParser(scaffoldParser1);

//            List<Point> points = new ArrayList<>();

//            for (int dy = 0; dy < 4; dy++) {
//                for (int dx = 0; dx < 4; dx++) {
//                    boolean isSet = ((shape>> (dy * 4 + dx)) & 0x1) != 0;
//                    if (isSet) {
//                        points.add(new Point(dx, dy));
//                    }
//                }
//            }

//            DungeonRoom dungeonRoom = new DungeonRoom(
//                    Sets.newHashSet(points),
//                    shape,
//                    color,
//                    new BlockPos(0, 70, 0),
//                    new BlockPos(32 * xWid - 1, 70, 32 * zWid - 1),
//                    fakeContext,
//                    Collections.emptySet());

//            fakeContext.getScaffoldParser().insertRoom(dungeonRoom);
//        }
//    }

//    @DGEventHandler
//    public void onWorldUnload(WorldEvent.Unload e) {
//        if (flag) {
//            EditingContext.endEditingSession();
//            DungeonsGuide.getDungeonsGuide().getDungeonFacade().setContext(null);
//            DungeonsGuide.getDungeonsGuide().getSkyblockStatus().setForceIsOnDungeon2(false);
//            blockUpdates = null;
//            flag = false;
//        }
//    }

    public class RoomSwitch extends AnnotatedImportOnlyWidget {
        @Bind(variableName = "uuid")
        public final BindableAttribute<String> uuid = new BindableAttribute<>(String.class);
        @Bind(variableName = "name")
        public final BindableAttribute<String> name = new BindableAttribute<>(String.class);
        @Bind(variableName = "roomColor")
        public final BindableAttribute<Integer> color = new BindableAttribute<>(Integer.class);
        @Bind(variableName = "shape")
        public final BindableAttribute<String> shape = new BindableAttribute<>(String.class);

        private DungeonRoomInfo info;
        public RoomSwitch(DungeonRoomInfo dungeonRoomInfo) {
            super(Identifier.parse("dungeonsguide:gui/features/roomedit/room.gui"));
            name.setValue(dungeonRoomInfo.getName());
            uuid.setValue(dungeonRoomInfo.getUuid().toString());
            StringBuilder builder = new StringBuilder();
            for (int dy = 0; dy < 4; dy++) {
                if (dy > 0)
                    builder.append("\n");
                for (int dx = 0; dx < 4; dx++) {
                    boolean isSet = ((dungeonRoomInfo.getShape() >> (dy * 4 + dx)) & 0x1) != 0;
                    builder.append(isSet ? "O" : " ");
                }
            }
            shape.setValue(builder.toString());

            int j = dungeonRoomInfo.getColor() & 255;

            int color;
            if (j / 4 == 0) {
                color = 0x00000000;
            } else {
                color = MapColor.getColorFromPackedId(j);
            }

            this.color.setValue(color);

            this.info = dungeonRoomInfo  ;
        }

        @On(functionName = "edit")
        public void edit() {
            // TODO: loads the room into a local single-player world through the 1.8.9 integrated server and chunk storage APIs; no 26.1 way to create and fill that world yet

//            FeatureRoomEdit.this.load(info);
//            // blahblah
        }

    }
}
