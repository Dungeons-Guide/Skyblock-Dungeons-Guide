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

package kr.syeyoung.dungeonsguide.mod.dungeon;

import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;

import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.dungeon.dataprovider.DungeonSpecificDataProvider;
import kr.syeyoung.dungeonsguide.mod.dungeon.dataprovider.DungeonSpecificDataProviderRegistry;
import kr.syeyoung.dungeonsguide.mod.dungeon.events.DungeonEventRecorder;
import kr.syeyoung.dungeonsguide.mod.dungeon.events.impl.DungeonNodataEvent;
import kr.syeyoung.dungeonsguide.mod.dungeon.events.impl.DungeonPercentageChangeEvent;
import kr.syeyoung.dungeonsguide.mod.dungeon.events.impl.DungeonPuzzleFailureEvent;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonMapConstantRetriever;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonMapLayout;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonRoomScaffoldParser;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.MapPlayerProcessor;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.PathfindPreset;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.RoomProcessor;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.bossfight.BossfightProcessor;
import kr.syeyoung.dungeonsguide.mod.events.impl.BossroomEnterEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.MapUpdateEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.utils.MapUtils;
import kr.syeyoung.dungeonsguide.mod.utils.TabListUtil;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChatReceivedEvent;

import org.joml.Vector2d;
import java.awt.*;
import java.util.*;
import java.util.List;
import kr.syeyoung.dungeonsguide.mod.dungeon.world.DGWorld;

public class DungeonContext {
    @Getter @Setter
    private String dungeonName;
    @Getter
    private final DGWorld world;
    @Getter
    private final MapPlayerProcessor mapPlayerMarkerProcessor;
    @Getter @Setter
    private DungeonRoomScaffoldParser scaffoldParser;
    @Getter
    private final DungeonEventRecorder recorder = new DungeonEventRecorder();

    @Getter
    private final PathfindPreset preset;

    @Getter
    private final List<RoomProcessor> globalRoomProcessors = new ArrayList<>();

    // bunch of statistics
    @Getter @Setter
    private long bossRoomEnterSeconds = -1;
    @Getter @Setter
    private long init = -1;
    @Getter @Setter
    private BlockPos bossroomSpawnPos = null;
    @Getter
    private boolean gotMimic = false;

    // observation => sensor fusion => new state

    // general info
    @Getter
    private final boolean trapRoomGen;

    @Getter private final int maxSpeed;
    @Getter private final double secretPercentage;

    @Getter
    public int percentage;

    public void setPercentage(int percentage) {
        this.percentage = percentage;
        recorder.createEvent(new DungeonPercentageChangeEvent(percentage));
    }

    @Getter
    private final PathfinderExecutorExecutor executor = new PathfinderExecutorExecutor(this);


    public void setGotMimic(boolean gotMimic) {
        this.gotMimic = gotMimic;
        recorder.createEvent(new DungeonNodataEvent("MIMIC_KILLED"));
    }

    @Getter
    @Setter
    private BossfightProcessor bossfightProcessor;

    @Getter
    private final Set<String> players = new HashSet<>();


    private final Vector2d doorOffset;
    private final BlockPos door;

    public DungeonContext(String dungeonName, DGWorld world) {
        this(dungeonName, world, FeatureRegistry.SECRET_PRECALC_LIST.getSelectedPreset());
    }
    public DungeonContext(String dungeonName, DGWorld world, PathfindPreset preset) {
        this.dungeonName = dungeonName;
        this.preset = preset;
        this.world = world;
        recorder.createEvent(new DungeonNodataEvent("DUNGEON_CONTEXT_CREATION"));
        mapPlayerMarkerProcessor = new MapPlayerProcessor(this);
        DungeonSpecificDataProvider doorFinder = DungeonSpecificDataProviderRegistry.getDoorFinder(getDungeonName());
        if (doorFinder != null) {
            trapRoomGen = doorFinder.isTrapSpawn(getDungeonName());
            secretPercentage = doorFinder.secretPercentage(getDungeonName());
            maxSpeed = doorFinder.speedSecond(getDungeonName());
        } else {
            throw new IllegalStateException("No door finder found");
        }

        doorOffset = doorFinder.findDoorOffset(world, getDungeonName());
        door = doorFinder.findDoor(world, getDungeonName());

        if (doorOffset == null || door == null) throw new IllegalStateException("?");


        init = System.currentTimeMillis();

        executor.start();
    }



    private final Rectangle roomBoundary = new Rectangle(-10, -10, 138, 138);

    public void tick() {
        if (scaffoldParser != null && bossRoomEnterSeconds == -1 && !roomBoundary.contains(scaffoldParser.getDungeonMapLayout().worldPointToMapPoint(Minecraft.getInstance().player.position()))) {
            bossRoomEnterSeconds = FeatureRegistry.DUNGEON_SBTIME.getTimeElapsed() / 1000;
            // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
            bossroomSpawnPos = Minecraft.getInstance().player.blockPosition();
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new BossroomEnterEvent());
            recorder.createEvent(new DungeonNodataEvent("BOSSROOM_ENTER"));
            DungeonSpecificDataProvider doorFinder = DungeonSpecificDataProviderRegistry.getDoorFinder(getDungeonName());
            if (doorFinder != null) {
                bossfightProcessor = doorFinder.createBossfightProcessor(world, getDungeonName());
            } else {
                ChatTransmitter.sendDebugChat(Component.literal("Error:: Null Data Providier"));
            }
        }

        if (scaffoldParser != null) {
            for (DungeonRoom dungeonRoom : scaffoldParser.getDungeonRoomList()) {
                if (!dungeonRoom.isMatched()) {
                    dungeonRoom.tryRematch();
                }
            }
            executor.setRoomIn(scaffoldParser.getRoomMap().get(getScaffoldParser().getDungeonMapLayout().worldPointToRoomPoint(Minecraft.getInstance().player.position())));
        }


        players.clear();
        players.addAll(TabListUtil.getPlayersInDungeon());
    }


    private boolean processed = false;
    private void processFinishedMap(byte[] mapData) {
        if (MapUtils.getMapColorAt(mapData, 0, 0) == 0) {
            return;
        }
        if (processed) {
            return;
        }
        processed = true;

        MapUtils.clearMap();
        MapUtils.record(mapData, 0, 0, Color.GREEN);


        FeatureRegistry.ETC_COLLECT_SCORE.collectDungeonRunData(mapData, this);
    }
    private int mapId = -1;
    public void onMapUpdate(MapUpdateEvent mapUpdateEvent) {
        MapId heldMap = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getInventory().getItem(8).get(DataComponents.MAP_ID);
        if (heldMap != null) {
            mapId = heldMap.id();
        } else if (mapId == -1 && mapUpdateEvent.getMapData().colors[0] == 0) { // dungeon map top left is ALWAYS 0.
            mapId = mapUpdateEvent.getMapId();
        }
        if (mapId != mapUpdateEvent.getMapId()) return;

        if (isEnded()) {
            processFinishedMap(mapUpdateEvent.getMapData().colors);
        }
        if (getScaffoldParser() == null) {
            DungeonMapLayout layout = DungeonMapConstantRetriever.beginParsingMap(mapUpdateEvent.getMapData().colors, door, doorOffset);
            if (layout != null)
                scaffoldParser = new DungeonRoomScaffoldParser(
                        layout,
                        this
                );
        } else {
            getScaffoldParser().processMap(mapUpdateEvent.getMapData());
        }
    }

    public void cleanup() {
        executor.interrupt();
    }

    @Getter
    private boolean ended = false;
    @Getter
    private boolean defeated = false;

    private static final ComponentMatcher PUZZLE_FAIL_START = ComponentMatcher.compile("^§[cl]PUZZLE FAIL! ");
    private static final ComponentMatcher PUZZLE_FAIL_END = ComponentMatcher.compile("§4Y§ci§6k§ee§as§2!$");
    private static final ComponentMatcher EXTRA_STATS = ComponentMatcher.compile("§6> §[el]EXTRA STATS §6<");
    private static final ComponentMatcher DEFEATED = ComponentMatcher.compile("§c☠ §eDefeated ");

    public void onChat(ChatReceivedEvent event) {
        Component component = event.message;
        String visible = TextUtils.getVisibleText(component);
        if (visible.contains("$DG-Comm")) {
            event.setCanceled(true);
            String actual = visible.substring(visible.indexOf("$DG-Comm"));
            String coords = actual.split(" ")[1];
            String secrets = actual.split(" ")[2];
            int x = Integer.parseInt(coords.split("/")[0]);
            int z = Integer.parseInt(coords.split("/")[1]);
            int secrets2 = Integer.parseInt(secrets);
            Point roomPt = scaffoldParser.getDungeonMapLayout().worldPointToRoomPoint(new BlockPos(x, 70, z));
            ChatTransmitter.sendDebugChat(Component.literal("Message from Other dungeons guide :: " + roomPt.x + " / " + roomPt.y + " total secrets " + secrets2));
            DungeonRoom dr = scaffoldParser.getRoomMap().get(roomPt);
            if (dr != null) {
                dr.setTotalSecrets(secrets2);
            }
        } else if (visible.contains("$DG-Mimic")) {
            setGotMimic(true);
        } else if (PUZZLE_FAIL_START.matches(component) && PUZZLE_FAIL_END.matches(component)) {
            recorder.createEvent(new DungeonPuzzleFailureEvent(visible.split(" ")[2], component));
        } else if (EXTRA_STATS.matches(component)) {
            recorder.createEvent(new DungeonNodataEvent("DUNGEON_END"));
            ended = true;
        } else if (DEFEATED.matches(component)) {
            defeated = true;
        }
    }
}
