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
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.SpongeSchematic;
import kr.syeyoung.dungeonsguide.mod.fakeserver.DungeonServerLaunchUtils;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
// import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.launcher.Main;
// import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.config.types.TCKeybind;
// import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonContext;
// import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonMapLayout;
// import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonRoomScaffoldParser;
// import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
// import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoomInfoRegistry;
import kr.syeyoung.dungeonsguide.mod.events.annotations.DGEventHandler;
// import kr.syeyoung.dungeonsguide.mod.events.impl.DGTickEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.BlockUpdateEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChunkLoadEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.KeyBindPressedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.render.world.CompiledBlockMesh;
import kr.syeyoung.dungeonsguide.mod.render.world.state.BlockGhostRenderState;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDungeonRooms;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
// import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import lombok.Getter;
// import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
// import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
// import net.minecraft.client.multiplayer.WorldClient;
// import net.minecraft.client.renderer.BlockRendererDispatcher;
// import net.minecraft.client.renderer.GlStateManager;
// import net.minecraft.client.renderer.Tessellator;
// import net.minecraft.client.renderer.WorldRenderer;
// import net.minecraft.client.renderer.texture.TextureMap;
// import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
// import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
// import net.minecraft.world.item.Items;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.nbt.NbtIo;
// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.server.MinecraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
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
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

// import java.awt.*;
// import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.stream.Collectors;

public class FeatureRoomEdit  extends SimpleFeature {
    public FeatureRoomEdit() {
        super("Debug", "Room Edit", "Allow editing dungeon rooms\n\nWarning: using this feature can break or freeze your Minecraft\nThis is for DEVELOPERS WHO KNOW WHAT THEY ARE DOING only", "advanced.roomedit", false);

        addParameter("key", new FeatureParameter<InputConstants.Key>("key", "Key", "Press to edit room", InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R), TCKeybind.INSTANCE));
    }

    // TODO: overwrite is kept for later; it reads the 1.8.9 MCEdit schematic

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

    private File f;

    private void loadSchm(File f) throws IOException {
        this.f = f;
        try (InputStream in = new GZIPInputStream(new FileInputStream(f))) {
            DungeonServerLaunchUtils.launchDungeonServerAndJoin(SpongeSchematic.read(in.readAllBytes()), (short) 1, (byte) 63, FeatureRegistry.SECRET_PRECALC_LIST.getSelectedPreset());
        }
        setBlockUpdates(null);
    }

    private void loadDgrun(File f) throws IOException {
        this.f = f;
        JsonObject json;
        try (Reader reader = new InputStreamReader(new GZIPInputStream(new FileInputStream(f)), StandardCharsets.UTF_8)) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        }

        int minX = json.get("minX").getAsInt(), minZ = json.get("minZ").getAsInt();
        JsonObject blockupdates = json.getAsJsonObject("blockupdates");
        List<BlockState> palette = new ArrayList<>();
        for (JsonElement state : blockupdates.getAsJsonArray("palette")) {
            try {
                palette.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state.getAsString(), false).blockState());
            } catch (CommandSyntaxException e) {
                throw new IOException(e);
            }
        }
        List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate> updates = new ArrayList<>();
        for (JsonElement batch : blockupdates.getAsJsonArray("batches")) {
            List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData> list = new ArrayList<>();
            for (JsonElement block : batch.getAsJsonObject().getAsJsonArray("blocks")) {
                JsonArray data = block.getAsJsonArray();
                BlockPos pos = new BlockPos(data.get(0).getAsInt() - minX, data.get(1).getAsInt(), data.get(2).getAsInt() - minZ);
                list.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData(pos, palette.get(data.get(3).getAsInt())));
            }
            updates.add(new FeatureCollectDungeonRooms.RoomInfo.BlockUpdate(list, batch.getAsJsonObject().get("time").getAsLong()));
        }

        SpongeSchematic schematic = SpongeSchematic.read(Base64.getDecoder().decode(json.get("schematic").getAsString()));
        DungeonServerLaunchUtils.launchDungeonServerAndJoin(schematic, json.get("shape").getAsShort(), json.get("color").getAsByte(), FeatureRegistry.SECRET_PRECALC_LIST.getSelectedPreset());
        setBlockUpdates(updates);
    }

    private void loadFile(File f) throws IOException {
        if (f.getName().endsWith(".dgrun")) {
            loadDgrun(f);
        } else {
            loadSchm(f);
        }
    }

    @Getter
    private List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate> blockUpdates;
    private final Map<ChunkPos, List<Pair<BlockPos, BlockState>>> recordedByChunk = new HashMap<>();
    private final Map<ChunkPos, CompiledBlockMesh> ghostMeshes = new HashMap<>();
    private final Set<ChunkPos> dirtyChunks = new HashSet<>();

    private void setBlockUpdates(List<FeatureCollectDungeonRooms.RoomInfo.BlockUpdate> blockUpdates) {
        this.blockUpdates = blockUpdates;
        for (CompiledBlockMesh mesh : ghostMeshes.values()) mesh.close();
        ghostMeshes.clear();
        recordedByChunk.clear();
        dirtyChunks.clear();
        if (blockUpdates == null) return;

        Set<Pair<BlockPos, BlockState>> recorded = new LinkedHashSet<>();
        for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate blockUpdate : blockUpdates) {
            for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
                recorded.add(Pair.of(updatedBlock.getPos(), updatedBlock.getBlock()));
            }
        }
        for (Pair<BlockPos, BlockState> update : recorded) {
            recordedByChunk.computeIfAbsent(new ChunkPos(update.getLeft().getX() >> 4, update.getLeft().getZ() >> 4), c -> new ArrayList<>()).add(update);
        }
        dirtyChunks.addAll(recordedByChunk.keySet());
    }

    // ghosts show recorded blocks that differ from the world, so a chunk's mesh is recompiled when the world changes there
    private void compileGhosts(ChunkPos chunkPos) {
        CompiledBlockMesh old = ghostMeshes.remove(chunkPos);
        if (old != null) old.close();
        Set<BlockPos> positions = new HashSet<>();
        try (CompiledBlockMesh.Builder builder = new CompiledBlockMesh.Builder(new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ()))) {
            for (Pair<BlockPos, BlockState> update : recordedByChunk.get(chunkPos)) {
                if (positions.add(update.getLeft())) builder.distantBox(update.getLeft(), 0x33FFFF00);
                if (Minecraft.getInstance().level.getBlockState(update.getLeft()) == update.getRight()) continue;
                if (update.getRight().is(Blocks.AIR)) {
                    builder.box(update.getLeft(), 0x50FF00FF);
                } else if (update.getRight().is(Blocks.BARRIER)) {
                    builder.box(update.getLeft(), 0x500000FF);
                } else {
                    builder.block(update.getLeft(), update.getRight(), 0x80FFFFFF);
                }
            }
            ghostMeshes.put(chunkPos, builder.build());
        }
    }

    @DGEventHandler
    public void showBlockUpdates(RenderWorldEvent event) {
        if (blockUpdates == null) return;
        if (Minecraft.getInstance().level == null) return;
        for (ChunkPos chunkPos : dirtyChunks) compileGhosts(chunkPos);
        dirtyChunks.clear();
        for (Map.Entry<ChunkPos, CompiledBlockMesh> mesh : ghostMeshes.entrySet()) {
            event.container.blockGhostRenderStates.add(new BlockGhostRenderState(mesh.getValue(), new BlockPos(mesh.getKey().getMinBlockX(), 0, mesh.getKey().getMinBlockZ())));
        }
    }

    @DGEventHandler
    public void onBlockUpdate(BlockUpdateEvent.Post event) {
        for (Pair<BlockPos, BlockState> updated : event.getUpdatedBlocks()) {
            ChunkPos chunkPos = new ChunkPos(updated.getLeft().getX() >> 4, updated.getLeft().getZ() >> 4);
            if (recordedByChunk.containsKey(chunkPos)) dirtyChunks.add(chunkPos);
        }
    }

    @DGEventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (recordedByChunk.containsKey(event.chunk.getPos())) dirtyChunks.add(event.chunk.getPos());
    }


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
            try {
                List<Path> files = Files.list(Paths.get(f.getParent()))
                        .sorted()
                        .collect(Collectors.toList());
                System.out.println(files);
                int nextFile = files.indexOf(Paths.get(f.toURI())) + 1;
                ChatTransmitter.sendDebugChat("Loading " + files.get(nextFile));
                loadFile(new File(files.get(nextFile).toUri()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        @On(functionName = "reload")
        public void reload() {
            DungeonServerLaunchUtils.reload();
        }

        @On(functionName = "prev")
        public void prev() {
            try {
                List<Path> files = Files.list(Paths.get(f.getParent()))
                        .sorted()
                        .collect(Collectors.toList());
                System.out.println(files);
                int nextFile = files.indexOf(Paths.get(f.toURI())) - 1;
                ChatTransmitter.sendDebugChat("Loading " + files.get(nextFile));
                loadFile(new File(files.get(nextFile).toUri()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        @On(functionName = "loadschematic")
        public  void loadSchematic() {
            String chosen;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.schem")).flip();
                chosen = TinyFileDialogs.tinyfd_openFileDialog("Choose a Schematic file", Main.getConfigDir().getAbsolutePath() + File.separator, filters, "Sponge Schematic", false);
            }
            if (chosen == null) return;
            try {
                loadSchm(new File(chosen));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        @On(functionName = "loaddgrun")
        public void loadDGRun() {
            String chosen;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.dgrun")).flip();
                chosen = TinyFileDialogs.tinyfd_openFileDialog("Choose a DG Run file", new File(Main.getConfigDir(), "runs").getAbsolutePath() + File.separator, filters, "DG Run", false);
            }
            if (chosen == null) return;
            try {
                loadDgrun(new File(chosen));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @DGEventHandler
    public void onKey(KeyBindPressedEvent event) {
        if (event.getKey().getValue() == GLFW.GLFW_KEY_F10) {
            Minecraft.getInstance().gui.setScreen(new GuiScreenAdapter(new RoomConfiguration()));
        }
    }

    // TODO: ends the editing session when leaving the fake world. WorldUnloadEvent doesn't fire on disconnect: Minecraft.disconnect clears level before updateLevelInEngines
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
            DungeonServerLaunchUtils.launchDungeonServerAndJoin(info, FeatureRegistry.SECRET_PRECALC_LIST.getSelectedPreset());
            setBlockUpdates(null);
        }

    }
}
