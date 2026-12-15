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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.TypeAdapter;
import com.google.gson.internal.Streams;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import com.mojang.authlib.properties.Property;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import kr.syeyoung.dungeonsguide.mod.gui.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.config.types.AColor;
import kr.syeyoung.dungeonsguide.mod.config.types.TCBoolean;
import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DgRun;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.SpongeSchematic;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonRoomScaffoldParser;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.events.annotations.DGEventHandler;
import kr.syeyoung.dungeonsguide.mod.fakeserver.DungeonServerLaunchUtils;
import kr.syeyoung.dungeonsguide.mod.events.impl.BlockUpdateEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChatReceivedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChunkLoadEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.DGTickEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.DungeonRoomDiscoveredEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.EntityEnterWorldEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.EntityExitWorldEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingDeathEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingTickEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.PlayerInteractEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.WorldUnloadEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Scaler;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.party.PartyContext;
import kr.syeyoung.dungeonsguide.mod.party.PartyManager;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.Pair;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import kr.syeyoung.dungeonsguide.mod.online.api.ApiClient;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.util.*;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class FeatureCollectDungeonRooms extends SimpleFeature {
    private static final Logger logger = LogManager.getLogger("DungeonsGuide");

    public FeatureCollectDungeonRooms() {
        super("Privacy", "Collect Dungeon Data", "Enable to allow sending anything inside dungeon to developers server\n\nThis option is to rebuild dungeon room data to implement better features\n\nDisable to opt out of it","etc.collectdungeon", true);
        addParameter("prompted", new FeatureParameter<Boolean>("prompted", "Was this prompted?", "Did this feature prompt for user apporval yet?", false, TCBoolean.INSTANCE));
    }


    private Map<Integer, EntityData> entityDataMap = new HashMap<>();
    private Map<ChunkPos, ChunkData> initialChunkDataMap = new HashMap<>();
    private Map<DungeonRoom, RoomInfo> roomInfoMap = new HashMap<>();

    @Data @Getter
    public static class EntityData {
        private int id;
        public String name;
        private String playerSkin;
        private Component armorstand;
        private transient ItemStack[] armoritems = new ItemStack[5];
        private Map<String, Double> attributes = new HashMap<>();

        private String type;

        @AllArgsConstructor @Data
        public static class EntityTrajectory {
            private enum Type {
                ENTER, MOVE, EXIT, DEATH
            }
            private Type type;
            private Vec3 pos;
            private long time;
        }
        private LinkedList<EntityTrajectory> trajectory = new LinkedList<>();
    }

    // sections are copies: chunk resends read into the live sections in place
    @AllArgsConstructor
    public static class ChunkData {
        private final int minSectionY;
        private final LevelChunkSection[] initialSections;
        private final List<Pair<BlockPos, CompoundTag>> initialBlockEntities;

        private BlockState getBlockState(BlockPos pos) {
            int index = (pos.getY() >> 4) - minSectionY;
            if (index < 0 || index >= initialSections.length) return Blocks.AIR.defaultBlockState();
            return initialSections[index].getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
        }
    }

    public static class RoomInfo {
        private List<DgRun.BlockUpdate> blockUpdates = new ArrayList<>();

        private List<Interaction> interactions = new ArrayList<>();
        @Data @AllArgsConstructor
        public static class Interaction {
            private long time;
            private BlockPos pos;
        }
        private List<ChatMessage> systemMessages = new ArrayList<>();
        @Data @AllArgsConstructor
        public static class ChatMessage {
            private long time;
            private Component chat;
        }


        private Map<Integer, EntityData> entityData = new HashMap<>();
        private LinkedList<EntityData.EntityTrajectory> playerTrajactory = new LinkedList<>();
        private int minX, minZ;
    }

    @DGEventHandler(triggerOutOfSkyblock = true, ignoreDisabled = true)
    public void onEntitySpawn(EntityEnterWorldEvent event) {
        if (event.entity instanceof ArmorStand) {
            return;
        }
        if (event.entity instanceof AbstractArrow) {
            return;
        }
        if (entityDataMap.get(event.entity.getId()) != null) return;
        EntityData entityData = new EntityData();
        entityData.id = event.entity.getId();
        entityData.trajectory.add(new EntityData.EntityTrajectory(
                EntityData.EntityTrajectory.Type.ENTER,
                event.entity.position(),
                System.currentTimeMillis()
        ));
        entityData.type = event.entity.getClass().getSimpleName();
        entityDataMap.put(event.entity.getId(), entityData);
        Point roompt = Optional.ofNullable(DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext())
                .map(DungeonContext::getScaffoldParser)
                .map(DungeonRoomScaffoldParser::getDungeonMapLayout)
                .map(a -> a.worldPointToRoomPoint(event.entity.position())).orElse(null);
        if (roompt == null) return;;
        DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
        DungeonRoom dungeonRoom = dungeonContext.getScaffoldParser().getRoomMap().get(roompt);
        if (dungeonRoom != null && roomInfoMap.containsKey(dungeonRoom)) {
            roomInfoMap.get(dungeonRoom).entityData.put(event.entity.getId(), entityData);
        }
    }

    @DGEventHandler(triggerOutOfSkyblock = true, ignoreDisabled = true)
    public void entityDeadWelp(EntityExitWorldEvent event) {
        for (int entityId : event.getEntityIds()) {
            EntityData entityData = entityDataMap.get(entityId);
            if (entityData != null) {
                entityData.trajectory.add(new EntityData.EntityTrajectory(EntityData.EntityTrajectory.Type.EXIT, null, System.currentTimeMillis()));
            }
        }
    }

    @DGEventHandler(ignoreDisabled = true)
    public void playerInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        BlockState blockState = Minecraft.getInstance().level.getBlockState(event.pos);
        if (blockState == null) return;
        if (!(blockState.getBlock() == Blocks.LEVER || blockState.getBlock() == Blocks.CHEST || blockState.getBlock() == Blocks.TRAPPED_CHEST || blockState.getBlock() instanceof AbstractSkullBlock)) {
            return;
        }
        DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
        if (dungeonContext == null|| dungeonContext.getScaffoldParser() == null) return;
        Point roompt = dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(event.pos);
        DungeonRoom dungeonRoom = dungeonContext.getScaffoldParser().getRoomMap().get(roompt);
        if (dungeonRoom == null) return;
        RoomInfo roomInfo = roomInfoMap.get(dungeonRoom);
        if (roomInfo == null) return;
        roomInfo.interactions.add(new RoomInfo.Interaction(System.currentTimeMillis(), event.pos));
    }

    @DGEventHandler(ignoreDisabled = true)
    public void onChat(ChatReceivedEvent event) {
        if (event.type == 2) return;
        if (!TextUtils.getVisibleText(event.message).contains(":")) {
            // this is not user message.
            if (Minecraft.getInstance().player == null) return;
            Vec3 pos = Minecraft.getInstance().player.position();

            DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            if (dungeonContext == null|| dungeonContext.getScaffoldParser() == null) return;
            Point roompt = dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(pos);
            DungeonRoom dungeonRoom = dungeonContext.getScaffoldParser().getRoomMap().get(roompt);
            if (dungeonRoom == null) return;
            RoomInfo roomInfo = roomInfoMap.get(dungeonRoom);
            if (roomInfo == null) return;

            roomInfo.systemMessages.add(new RoomInfo.ChatMessage(System.currentTimeMillis(), event.message));
        }
    }
    private int lastNo = 0;
    private int totalSecret = 0;
    @DGEventHandler(ignoreDisabled = true)
    public void onTick(DGTickEvent tickEvent) {
        int secret = FeatureRegistry.DUNGEON_SECRETS_ROOM.getLatestCurrSecrets();
        int total = FeatureRegistry.DUNGEON_SECRETS_ROOM.getLatestTotalSecrets();
        if (secret != lastNo || total != totalSecret) {
            lastNo = secret;
            totalSecret = total;
            Vec3 pos = Minecraft.getInstance().player.position();

            DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
            if (dungeonContext == null|| dungeonContext.getScaffoldParser() == null) return;
            Point roompt = dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(pos);
            DungeonRoom dungeonRoom = dungeonContext.getScaffoldParser().getRoomMap().get(roompt);
            if (dungeonRoom == null) return;
            RoomInfo roomInfo = roomInfoMap.get(dungeonRoom);
            if (roomInfo == null) return;

            roomInfo.systemMessages.add(new RoomInfo.ChatMessage(System.currentTimeMillis(), Component.literal("SECRET UPDATE: "+secret+"/"+total)));
        }

        DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
        if (dungeonContext == null || dungeonContext.getScaffoldParser() == null) return;
        Point roompt = dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(Minecraft.getInstance().player.position());
        DungeonRoom dungeonRoom = dungeonContext.getScaffoldParser().getRoomMap().get(roompt);
        if (dungeonRoom == null) return;
        RoomInfo roomInfo = roomInfoMap.get(dungeonRoom);
        if (roomInfo == null) return;
        if (roomInfo.playerTrajactory.size() == 0 || roomInfo.playerTrajactory.getLast().getPos() == null || roomInfo.playerTrajactory.getLast().getPos().distanceToSqr(Minecraft.getInstance().player.position()) > 0.1f) {
            roomInfo.playerTrajactory.add(new EntityData.EntityTrajectory(EntityData.EntityTrajectory.Type.MOVE, Minecraft.getInstance().player.position(), System.currentTimeMillis()));
        }
    }

    @DGEventHandler(triggerOutOfSkyblock = true, ignoreDisabled = true)
    public void onEntityAttributeUpdate(LivingTickEvent event) {
        if (event.entityLiving instanceof ArmorStand) {
            return;
        }
        if (event.entity instanceof AbstractArrow) {
            return;
        }
        EntityData entityData = entityDataMap.get(event.entity.getId());
        if (entityData == null) {
            return;
        }
        entityData.id = event.entity.getId();

        if (event.entity instanceof RemotePlayer && entityData.playerSkin == null) {
            entityData.playerSkin = ((RemotePlayer) event.entity).getGameProfile().properties().get("textures").stream().findFirst().map(Property::value).orElse(null);
        }

        List<Entity> entityList = event.entity.level().getEntities(event.entity, new AABB(-0.2,-0.2,-0.2,0.2,0.2,0.2).move(event.entity.getX(), event.entity.getY()+event.entity.getBbHeight(), event.entity.getZ()), e -> e instanceof ArmorStand);
        Entity theEntity =entityList.stream().min(Comparator.comparingDouble(a -> Math.abs(a.getX() - event.entityLiving.getX()) + Math.abs(a.getZ() - event.entityLiving.getZ()))).orElse(null);

        if (theEntity != null && entityData.armorstand == null)
            entityData.armorstand = theEntity.getDisplayName();

        entityData.name = event.entityLiving.getName().getString();

        if (!event.entityLiving.getMainHandItem().isEmpty())
            entityData.armoritems[4] = event.entityLiving.getMainHandItem().copy();
        if (!event.entityLiving.getItemBySlot(EquipmentSlot.FEET).isEmpty())
            entityData.armoritems[0] = event.entityLiving.getItemBySlot(EquipmentSlot.FEET).copy();
        if (!event.entityLiving.getItemBySlot(EquipmentSlot.LEGS).isEmpty())
            entityData.armoritems[1] = event.entityLiving.getItemBySlot(EquipmentSlot.LEGS).copy();
        if (!event.entityLiving.getItemBySlot(EquipmentSlot.CHEST).isEmpty())
            entityData.armoritems[2] = event.entityLiving.getItemBySlot(EquipmentSlot.CHEST).copy();
        if (!event.entityLiving.getItemBySlot(EquipmentSlot.HEAD).isEmpty())
            entityData.armoritems[3] = event.entityLiving.getItemBySlot(EquipmentSlot.HEAD).copy();
        if (entityData.trajectory.getLast() == null || entityData.trajectory.getLast().getPos() == null || entityData.trajectory.getLast().getPos().distanceToSqr(event.entity.position()) > 0.1f) {
            entityData.trajectory.add(new EntityData.EntityTrajectory(EntityData.EntityTrajectory.Type.MOVE, event.entity.position(), System.currentTimeMillis()));
        }
    }

    @DGEventHandler
    public void onEntityDespawn(LivingDeathEvent event) {
        EntityData entityData = entityDataMap.get(event.entity.getId());
        if (entityData != null) {
            entityData.trajectory.add(new EntityData.EntityTrajectory(EntityData.EntityTrajectory.Type.DEATH, event.entity.position(), System.currentTimeMillis()));
        }
    }

    @DGEventHandler(triggerOutOfSkyblock = true)
    public void onChunkLoad(ChunkLoadEvent chunkLoadEvent) {
        LevelChunk chunk = chunkLoadEvent.chunk;
        if (initialChunkDataMap.containsKey(chunk.getPos())) return;

        LevelChunkSection[] sections = chunk.getSections();
        if (Arrays.stream(sections).allMatch(LevelChunkSection::hasOnlyAir)) return;
        LevelChunkSection[] copies = new LevelChunkSection[sections.length];
        for (int i = 0; i < sections.length; i++) {
            copies[i] = sections[i].copy();
        }
        List<Pair<BlockPos, CompoundTag>> blockEntities = new ArrayList<>();
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            CompoundTag wrapper = new CompoundTag();
            wrapper.putString("Id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType()).toString());
            wrapper.put("Data", blockEntity.saveWithoutMetadata(chunk.getLevel().registryAccess()));
            blockEntities.add(Pair.of(blockEntity.getBlockPos(), wrapper));
        }
        initialChunkDataMap.put(chunk.getPos(), new ChunkData(chunk.getMinSectionY(), copies, blockEntities));
    }

    @DGEventHandler(triggerOutOfSkyblock = true, ignoreDisabled = true)
    public void onBlockUpdate(BlockUpdateEvent.Pre blockUpdateEvent) {
        DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
        if (dungeonContext == null|| dungeonContext.getScaffoldParser() == null) return;
        Map<DungeonRoom, List<Pair<BlockPos, BlockState>>> updatePerRoom = blockUpdateEvent.getUpdatedBlocks().stream()
                .filter(a -> {
                    Point roompt = dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(a.getLeft());
                    return dungeonContext.getScaffoldParser().getRoomMap().get(roompt) != null;
                })
                .collect(Collectors.groupingBy(a -> {
                            Point roompt = dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(a.getLeft());
                            return dungeonContext.getScaffoldParser().getRoomMap().get(roompt);
                        }));

        for (Map.Entry<DungeonRoom, List<Pair<BlockPos, BlockState>>> dungeonRoomListEntry : updatePerRoom.entrySet()) {
            RoomInfo roomInfo = roomInfoMap.get(dungeonRoomListEntry.getKey());
            if (roomInfo  == null) continue;
            roomInfo.blockUpdates.add(new DgRun.BlockUpdate(dungeonRoomListEntry.getValue().stream().map(it -> new DgRun.BlockUpdate.BlockUpdateData(it.getLeft(), it.getRight())).collect(Collectors.toList()), System.currentTimeMillis()));
            roomInfo.minX = dungeonRoomListEntry.getKey().getRoomBounds().getMin().getX();
            roomInfo.minZ = dungeonRoomListEntry.getKey().getRoomBounds().getMin().getZ();

        }
    }
    @DGEventHandler(triggerOutOfSkyblock = true, ignoreDisabled = true)
    public void onDungeonRoomDiscover(DungeonRoomDiscoveredEvent discoveredEvent) {
        if (DungeonServerLaunchUtils.isDungeonIntegratedServerRunning()) return;
        DungeonRoom dungeonRoom = discoveredEvent.getDungeonRoom();
        DungeonContext dungeonContext = DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext();
        if (dungeonContext != dungeonRoom.getContext()) return;

        RoomInfo roomInfo = new RoomInfo();
        for (EntityData value : entityDataMap.values()) {
            if (dungeonRoom.getUnitPoints().contains(dungeonContext.getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(BlockPos.containing(value.trajectory.getFirst().pos)))) {
                roomInfo.entityData.put(value.id, value);
            }
        }

        roomInfoMap.put(dungeonRoom, roomInfo);
    }

    @AllArgsConstructor
    private static class FinishedRoom {
        private final DgRun run;
        private final RoomInfo roomInfo;
        private final BlockPos min;
        private final int width, length;
    }

    @DGEventHandler(triggerOutOfSkyblock = true, ignoreDisabled = true)
    public void onWorldLoad(WorldUnloadEvent event) {
        Map<DungeonRoom, RoomInfo> rooms = roomInfoMap;
        Map<ChunkPos, ChunkData> chunks = initialChunkDataMap;
        entityDataMap = new HashMap<>();
        roomInfoMap = new HashMap<>();
        initialChunkDataMap = new HashMap<>();
        if (!isEnabled() || rooms.isEmpty()) return;

        String correlationId = Optional.ofNullable(PartyManager.INSTANCE.getPartyContext())
                .map(PartyContext::getPartyID)
                .orElse(UUID.randomUUID().toString());
        List<FinishedRoom> finished = new ArrayList<>();
        for (Map.Entry<DungeonRoom, RoomInfo> dungeonRoomRoomInfoEntry : rooms.entrySet()) {
            DungeonRoom dungeonRoom = dungeonRoomRoomInfoEntry.getKey();
            DgRun run = new DgRun();
            DungeonRoomInfo dri = dungeonRoom.getDungeonRoomInfo();
            if (dri != null) {
                run.setUuid(dri.getUuid());
                run.setName(dri.getName());
            }
            run.setRot(dungeonRoom.getRoomMatcher().getRotation());
            run.setDungeon(dungeonRoom.getContext().getDungeonName());
            run.setCorrelation(correlationId);
            run.setMinX(dungeonRoom.getRoomBounds().getMin().getX());
            run.setMinZ(dungeonRoom.getRoomBounds().getMin().getZ());
            run.setShape(dungeonRoom.getRoomBounds().getShape());
            run.setColor(dungeonRoom.getColor());
            run.setSecrets(dungeonRoom.getTotalSecrets());

            BlockPos min = dungeonRoom.getRoomBounds().getMin();
            BlockPos max = dungeonRoom.getRoomBounds().getMax();
            boolean allChunksCaptured = true;
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++)
                for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++)
                    if (!chunks.containsKey(new ChunkPos(cx, cz))) allChunksCaptured = false;
            if (!allChunksCaptured) continue;
            finished.add(new FinishedRoom(run, dungeonRoomRoomInfoEntry.getValue(), min, max.getX() - min.getX() + 1, max.getZ() - min.getZ() + 1));
        }
        RegistryAccess registryAccess = event.world.registryAccess();
        writer.execute(() -> {
            try {
                JSONObject floors = new JSONObject(ApiClient.get("/v3/rooms/unneeded", null)).getJSONObject("floors");
                Map<String, Set<String>> fetched = new HashMap<>();
                for (String floor : floors.keySet()) {
                    Set<String> uuids = new HashSet<>();
                    for (Object uuid : floors.getJSONArray(floor)) uuids.add(uuid.toString().toLowerCase(Locale.ROOT));
                    fetched.put(floor, uuids);
                }
                unneeded = fetched;
            } catch (IOException | JSONException e) {
                logger.warn("Failed to fetch the unneeded rooms, using the last list", e);
            }
            for (FinishedRoom room : finished) {
                if (room.run.getUuid() != null && unneeded.getOrDefault(room.run.getDungeon(), Set.of()).contains(room.run.getUuid().toString())) continue;
                try {
                    uploadRoom(room, chunks, registryAccess);
                } catch (IOException e) {
                    logger.warn("Failed to upload room {} of {}", room.run.getName(), room.run.getDungeon(), e);
                } catch (RuntimeException e) {
                    logger.error("Failed to build room {} of {}", room.run.getName(), room.run.getDungeon(), e);
                    FeatureCollectDiagnostics.queueSendLogAsync(e);
                }
            }
        });
    }


    private volatile Map<String, Set<String>> unneeded = Map.of();

    private static final Executor writer = Executors
            .newSingleThreadExecutor(new ThreadFactoryBuilder()
                    .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
                    .setNameFormat("DG-Room-Collector-%d").build());

    private void uploadRoom(FinishedRoom room, Map<ChunkPos, ChunkData> chunks, RegistryAccess registryAccess) throws IOException {
        DynamicOps<JsonElement> ops = registryAccess.createSerializationContext(JsonOps.INSTANCE);
        Gson gson = new GsonBuilder()
                .disableHtmlEscaping()
                .registerTypeAdapter(Vec3.class, new TypeAdapter<Vec3>() {
                    @Override
                    public void write(JsonWriter out, Vec3 value) throws IOException {
                        if (value == null) {
                            out.nullValue();
                            return;
                        }
                        out.beginArray().value(value.x).value(value.y).value(value.z).endArray();
                    }

                    @Override
                    public Vec3 read(JsonReader in) throws IOException {
                        return null;
                    }
                })
                .registerTypeHierarchyAdapter(Component.class, new TypeAdapter<Component>() {
                    @Override
                    public void write(JsonWriter out, Component value) throws IOException {
                        if (value == null) {
                            out.nullValue();
                            return;
                        }
                        Streams.write(ComponentSerialization.CODEC.encodeStart(ops, value).getOrThrow(), out);
                    }

                    @Override
                    public Component read(JsonReader in) throws IOException {
                        return null;
                    }
                })
                .create();

        DgRun run = room.run;
        RoomInfo roomInfo = room.roomInfo;
        run.setEntities(gson.toJsonTree(roomInfo.entityData));
        run.setBlockUpdates(roomInfo.blockUpdates);
        run.setChats(gson.toJsonTree(roomInfo.systemMessages));
        run.setInteractions(gson.toJsonTree(roomInfo.interactions));
        run.setPlayer(gson.toJsonTree(roomInfo.playerTrajactory));
        run.setSchematic(createSchematic(room, chunks));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        run.write(bytes);
        HttpURLConnection connection = ApiClient.open("/v3/rooms/runs", null);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/gzip");
        connection.setDoOutput(true);
        try (OutputStream out = connection.getOutputStream()) {
            bytes.writeTo(out);
        }
        ApiClient.Response response = ApiClient.read(connection);
        if (response.code() >= 400) throw new IOException("HTTP " + response.code() + " from " + connection.getURL() + ": " + response.body());
    }

    private SpongeSchematic createSchematic(FinishedRoom room, Map<ChunkPos, ChunkData> chunks) {
        SpongeSchematic schematic = new SpongeSchematic(room.width, 256, room.length, new int[]{0, -70, 0});
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 256; y++) {
            for (int z = 0; z < room.length; z++) {
                for (int x = 0; x < room.width; x++) {
                    pos.set(room.min.getX() + x, y, room.min.getZ() + z);
                    ChunkData chunkData = chunks.get(new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4));
                    if (chunkData == null) continue;
                    schematic.setBlock(x, y, z, chunkData.getBlockState(pos));
                }
            }
        }

        for (int cz = room.min.getZ() >> 4; cz <= (room.min.getZ() + room.length - 1) >> 4; cz++) {
            for (int cx = room.min.getX() >> 4; cx <= (room.min.getX() + room.width - 1) >> 4; cx++) {
                ChunkData chunkData = chunks.get(new ChunkPos(cx, cz));
                if (chunkData == null) continue;
                for (Pair<BlockPos, CompoundTag> blockEntity : chunkData.initialBlockEntities) {
                    BlockPos at = blockEntity.getLeft();
                    int x = at.getX() - room.min.getX(), z = at.getZ() - room.min.getZ();
                    if (x < 0 || z < 0 || x >= room.width || z >= room.length || at.getY() < 0 || at.getY() >= 256) continue;
                    CompoundTag wrapper = blockEntity.getRight().copy();
                    wrapper.putIntArray("Pos", new int[]{x, at.getY(), z});
                    schematic.getBlockEntities().add(wrapper);
                }
            }
        }
        return schematic;
    }


    @DGEventHandler
    public void onRender(RenderWorldEvent event) {
        if (!FeatureRegistry.DEBUG.isEnabled()) return;
        if (DungeonsGuide.getDungeonsGuide().getDungeonFacade().getContext() == null) return;

        Entity hovered = Minecraft.getInstance().crosshairPickEntity;
        if (hovered == null) return;
        EntityData entityData = entityDataMap.get(hovered.getId());
        if (entityData == null) {
            RenderUtils.drawTextAtWorld(event.container, "??Unknown??", (float) hovered.getX(), (float) hovered.getY()+3, (float) hovered.getZ(), 0xFF000000, 0.02f, false, true, event.partialTicks);
        } else {
            if (entityData.getArmorstand() != null)
                RenderUtils.drawTextAtWorld(event.container, entityData.getArmorstand(), (float) hovered.getX(), (float) hovered.getY()+3, (float) hovered.getZ(), 0xFF000000, 0.02f, false, true, event.partialTicks);
            RenderUtils.drawTextAtWorld(event.container, entityData.getType(), (float) hovered.getX(), (float) hovered.getY()+3.2f, (float) hovered.getZ(), 0xFF00FF00, 0.02f, false, true, event.partialTicks);
            Vec3 pos = entityData.getTrajectory().getFirst().getPos();
            RenderUtils.renderBeaconBeam(
                    event.container,
                    pos.x,
                    pos.y,
                    pos.z,
                    new AColor(0, 255, 0, 255),
                    event.partialTicks
            );
            List<Vec3> lines = new ArrayList<>();
            for (EntityData.EntityTrajectory entityTrajectory : entityData.getTrajectory()) {
                if (entityTrajectory.getPos() == null) {
                    RenderUtils.drawLinesVec3(event.container, lines, new AColor(0,255,0,255), 1.0f, event.partialTicks, false);
                    lines.clear();
                    continue;
                }
                lines.add(entityTrajectory.getPos());
            }
            RenderUtils.drawLinesVec3(event.container, lines, new AColor(0,255,0,255), 1.0f, event.partialTicks, false);
        }
    }
}
