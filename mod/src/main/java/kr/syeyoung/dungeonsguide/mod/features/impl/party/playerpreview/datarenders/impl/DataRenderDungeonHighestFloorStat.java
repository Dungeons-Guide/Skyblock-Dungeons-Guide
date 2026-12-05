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

package kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.impl;


import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.PlayerProfile;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.dataclasses.DungeonSpecificData;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.dataclasses.DungeonStat;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.dataclasses.DungeonType;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.dataclasses.FloorSpecificData;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.IDataRenderer;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.client.Minecraft;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.gui.Font;

import java.awt.*;
import java.util.Arrays;
import java.util.List;

public class DataRenderDungeonHighestFloorStat implements IDataRenderer {
    private final DungeonType dungeonType;
    public DataRenderDungeonHighestFloorStat(DungeonType dungeonType) {
        this.dungeonType = dungeonType;
    }

    @Override
    public Dimension renderData(RenderingContext context, PlayerProfile playerProfile) {
        Font fr = Minecraft.getInstance().font;

        boolean flag = false;
        DungeonSpecificData<DungeonStat> dungeonStatDungeonSpecificData = playerProfile.getDungeonStats().get(dungeonType);
        if (dungeonStatDungeonSpecificData != null) {
            if (dungeonStatDungeonSpecificData.getData().getHighestCompleted() != -1) {
                FloorSpecificData<DungeonStat.PlayedFloor> playedFloorFloorSpecificData = dungeonStatDungeonSpecificData.getData().getPlays().get(dungeonStatDungeonSpecificData.getData().getHighestCompleted());
                String floorName = (dungeonType == DungeonType.CATACOMBS ? "F" : "M") + dungeonStatDungeonSpecificData.getData().getHighestCompleted();
                if (playedFloorFloorSpecificData != null) {
                    flag = true;
                    context.drawString("§bH: " + floorName + " §a" + playedFloorFloorSpecificData.getData().getBestScore() + " §f" + playedFloorFloorSpecificData.getData().getCompletions() + "§7/§f" + playedFloorFloorSpecificData.getData().getWatcherKills() + "§7/§f" + playedFloorFloorSpecificData.getData().getTimes_played() + " §7(" + (int) (playedFloorFloorSpecificData.getData().getCompletions() *100/ (double) playedFloorFloorSpecificData.getData().getWatcherKills()) + "%)", 0, 0, -1, false);
                    context.drawString("§6S+ §e" + (playedFloorFloorSpecificData.getData().getFastestTimeSPlus() != -1 ? TextUtils.formatTime(playedFloorFloorSpecificData.getData().getFastestTimeSPlus()) : "§7N/A") + " §6S §e" + (playedFloorFloorSpecificData.getData().getFastestTimeS() != -1 ? TextUtils.formatTime(playedFloorFloorSpecificData.getData().getFastestTimeS()) : "§7N/A"), 0, fr.lineHeight, -1, false);
                }
            }
        }
        if (!flag) {
            context.drawString("§cNo Highest Floor for ", 0,0,-1, false);
            context.drawString("§c"+dungeonType.getFamiliarName(), 0,fr.lineHeight,-1, false);
        }

        return getDimension();
    }

    @Override
    public Dimension renderDummy(RenderingContext context) {
        Font fr = Minecraft.getInstance().font;
        String floorName = (dungeonType == DungeonType.CATACOMBS ? "F" : "M") + "9";


        context.drawString("§bH: "+floorName+" §a305 §f10§7/§f35§7/§f50 §7("+(int)(1000.0/35.0)+"%)", 0,0,-1, false);
        context.drawString("§6S+ §e10m 53s §6S §e15m 13s", 0, fr.lineHeight, -1, false);
        return getDimension();
    }

    @Override
    public Dimension getDimension() {
        return new Dimension(100, Minecraft.getInstance().font.lineHeight*2);
    }

    @Override
    public List<Component> onHover(PlayerProfile playerProfile) {

        DungeonSpecificData<DungeonStat> dungeonStatDungeonSpecificData = playerProfile.getDungeonStats().get(dungeonType);
        if (dungeonStatDungeonSpecificData == null) return null;
        if (dungeonStatDungeonSpecificData.getData().getHighestCompleted() == -1) return null;
        FloorSpecificData<DungeonStat.PlayedFloor> playedFloorFloorSpecificData = dungeonStatDungeonSpecificData.getData().getPlays().get( dungeonStatDungeonSpecificData.getData().getHighestCompleted());
        if (playedFloorFloorSpecificData == null) return null;
        String floorName = (dungeonType == DungeonType.CATACOMBS ? "F" : "M") + dungeonStatDungeonSpecificData.getData().getHighestCompleted();

        return Arrays.asList(
                Component.literal("§bFloor "+floorName),
                Component.literal("§bBest Score§7: §f"+playedFloorFloorSpecificData.getData().getBestScore()),
                Component.literal("§bTotal Completions§7: §f"+playedFloorFloorSpecificData.getData().getCompletions()),
                Component.literal("§bTotal Watcher kills§7: §f"+playedFloorFloorSpecificData.getData().getWatcherKills()),
                Component.literal("§bTotal Runs§7: §f"+playedFloorFloorSpecificData.getData().getTimes_played()),
                Component.literal("§bFastest S+§7: §f"+(playedFloorFloorSpecificData.getData().getFastestTimeSPlus() != -1? TextUtils.formatTime(playedFloorFloorSpecificData.getData().getFastestTimeSPlus()) : "§7N/A")),
                Component.literal("§bFastest S§7: §f"+(playedFloorFloorSpecificData.getData().getFastestTimeS() != -1? TextUtils.formatTime(playedFloorFloorSpecificData.getData().getFastestTimeS()) : "§7N/A")),
                Component.literal("§bFastest Run§7: §f"+(playedFloorFloorSpecificData.getData().getFastestTime() != -1? TextUtils.formatTime(playedFloorFloorSpecificData.getData().getFastestTime()) : "§7N/A")),
                Component.literal("§bMost Mobs Killed§7: §f"+playedFloorFloorSpecificData.getData().getMostMobsKilled()),
                Component.literal("§bTotal Mobs Killed§7: §f"+playedFloorFloorSpecificData.getData().getMobsKilled())
        );
    }
}
