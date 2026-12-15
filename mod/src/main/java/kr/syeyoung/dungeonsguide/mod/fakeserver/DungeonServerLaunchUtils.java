package kr.syeyoung.dungeonsguide.mod.fakeserver;

import com.google.common.collect.Sets;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.SpongeSchematic;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonMapLayout;
import kr.syeyoung.dungeonsguide.mod.dungeon.map.DungeonRoomScaffoldParser;
import kr.syeyoung.dungeonsguide.mod.dungeon.world.MinecraftWorld;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.PathfindPreset;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.events.impl.DungeonLeftEvent;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.apache.commons.io.FileUtils;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DungeonServerLaunchUtils {
    private static final String WORLD_ID = "fakeworld";

    public static void launchDungeonServerAndJoin(DungeonRoomInfo dungeonRoomInfo, PathfindPreset preset) {
        if (!dungeonRoomInfo.hasSchematic()) throw new IllegalArgumentException("Invalid DRI");
        lastLoadedRoom = dungeonRoomInfo;
        launch(dungeonRoomInfo.getSpongeSchematic(), dungeonRoomInfo.getShape(), dungeonRoomInfo.getColor(), preset);
    }

    public static void launchDungeonServerAndJoin(SpongeSchematic spongeSchematic, short roomShape, byte roomColor, PathfindPreset preset) {
        lastLoadedRoom = null;
        launch(spongeSchematic, roomShape, roomColor, preset);
    }

    public static void reload() {
        if (schematic == null) return;
        launch(schematic, shape, color, lastLoadedPreset);
    }

    private static void launch(SpongeSchematic spongeSchematic, short roomShape, byte roomColor, PathfindPreset preset) {
        schematic = spongeSchematic;
        shape = roomShape;
        color = roomColor;
        lastLoadedPreset = preset;
        byte[] schematicBytes;
        try {
            schematicBytes = spongeSchematic.write();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new DungeonLeftEvent());
        DungeonsGuide.getDungeonsGuide().getDungeonFacade().setContext(null);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
        }
        deleteWorld();

        LevelSettings levelSettings = new LevelSettings("dungeonsguide", GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        new WorldOpenFlows(minecraft, LevelStorageSource.createDefault(DungeonsGuide.getDungeonsGuide().getConfigDir().toPath())).createFreshLevel(
                WORLD_ID, levelSettings, new WorldOptions(0, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions().replaceOverworldGenerator(registries,
                        new DungeonRoomChunkGenerator(new FixedBiomeSource(registries.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_VOID)), schematicBytes)),
                new TitleScreen());
    }

    public static void deleteWorld() {
        try {
            FileUtils.deleteDirectory(new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), WORLD_ID));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void createContext() {
        if (schematic == null) return;
        DungeonContext fakeContext = new DungeonContext("TEST DG", new MinecraftWorld(Minecraft.getInstance().level), lastLoadedPreset);
        DungeonsGuide.getDungeonsGuide().getDungeonFacade().setContext(fakeContext);
        DungeonsGuide.getDungeonsGuide().getSkyblockStatus().setForceIsOnDungeon(true);
        DungeonMapLayout dungeonMapLayout = new DungeonMapLayout(
                new Dimension(16, 16),
                5,
                new Point(0,0),
                new BlockPos(0,70,0)
        );
        DungeonRoomScaffoldParser scaffoldParser1 = new DungeonRoomScaffoldParser(dungeonMapLayout, fakeContext);
        fakeContext.setScaffoldParser(scaffoldParser1);

        List<Point> points = new ArrayList<>();

        for (int dy = 0; dy < 4; dy++) {
            for (int dx = 0; dx < 4; dx++) {
                boolean isSet = ((shape>> (dy * 4 + dx)) & 0x1) != 0;
                if (isSet) {
                    points.add(new Point(dx, dy));
                }
            }
        }

        DungeonRoom dungeonRoom = new DungeonRoom(
                Sets.newHashSet(points),
                shape,
                color,
                new BlockPos(0, 70, 0),
                new BlockPos(32 * ((schematic.getWidth() + 5) / 32) - 1, 70, 32 * ((schematic.getLength() + 5) / 32) - 1),
                fakeContext,
                Collections.emptySet());

        fakeContext.getScaffoldParser().insertRoom(dungeonRoom);
    }

    @Getter
    private static DungeonRoomInfo lastLoadedRoom;
    private static PathfindPreset lastLoadedPreset;
    private static SpongeSchematic schematic;
    private static short shape;
    private static byte color;

    public static boolean isDungeonIntegratedServerRunning() {
        return Minecraft.getInstance().getSingleplayerServer() instanceof DungeonIntegratedServer server && server.isRunning();
    }
}
