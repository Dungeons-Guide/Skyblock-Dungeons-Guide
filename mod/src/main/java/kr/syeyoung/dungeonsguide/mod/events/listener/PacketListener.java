/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2023  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.events.listener;

import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.events.impl.*;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.bossbar.BossBar;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.bossbar.BossBarManager;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.map.MapDataManager;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.scoreboard.Objective;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.scoreboard.ScoreboardManager;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabList;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabListEntry;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.NameTagVisibility;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.Team;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.TeamManager;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import org.apache.commons.lang3.tuple.Pair;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;

import java.util.*;

public class PacketListener {

    @SubscribeEvent
    public void packetProcessPost(PacketProcessedEvent.Post post) {
        Packet<?> packet = post.packet;
        if (packet instanceof ClientboundContainerSetContentPacket) {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new WindowUpdateEvent((ClientboundContainerSetContentPacket) packet, null));
        } else if (packet instanceof ClientboundContainerSetSlotPacket) {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new WindowUpdateEvent( null, (ClientboundContainerSetSlotPacket) packet));
        } else if (packet instanceof ClientboundBlockUpdatePacket) {
            BlockUpdateEvent blockUpdateEvent = new BlockUpdateEvent.Post();
            blockUpdateEvent.getUpdatedBlocks().add(Pair.of(
                    ((ClientboundBlockUpdatePacket) packet).getPos(), ((ClientboundBlockUpdatePacket) packet).getBlockState()));
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(blockUpdateEvent);
        } else if (packet instanceof ClientboundSectionBlocksUpdatePacket) {
            BlockUpdateEvent blockUpdateEvent = new BlockUpdateEvent.Post();
            ((ClientboundSectionBlocksUpdatePacket) packet).runUpdates((pos, state) -> blockUpdateEvent.getUpdatedBlocks().add(Pair.of(pos.immutable(), state)));
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(blockUpdateEvent);
        } else if (packet instanceof ClientboundSetTitleTextPacket || packet instanceof ClientboundSetSubtitleTextPacket
                || packet instanceof ClientboundSetTitlesAnimationPacket || packet instanceof ClientboundClearTitlesPacket) {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new TitleEvent(packet));
        } else if (packet instanceof ClientboundPlayerInfoUpdatePacket) {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new PlayerListItemPacketEvent((ClientboundPlayerInfoUpdatePacket) packet));
        } else if (packet instanceof ClientboundMapItemDataPacket) {
            ClientboundMapItemDataPacket mapPacket = (ClientboundMapItemDataPacket) packet;
            MapItemSavedData mapData = MapDataManager.INSTANCE.createMapData(mapPacket.mapId().id(), mapPacket.scale(), mapPacket.locked());
            try {
                mapPacket.applyToMap(mapData);
            } catch (Exception ignored) {} // hypixel seem to be sending bad map datas.
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new MapUpdateEvent(mapPacket.mapId().id(), mapData));
        }
    }

    private static Component copy(Component component) {
        return component == null ? null : TextUtils.copyComponent(component);
    }

    @SubscribeEvent
    public void onPrePacketProcess(PacketProcessedEvent.Pre event) {
        Packet<?> packet = event.packet;
        if (packet instanceof ClientboundBlockUpdatePacket) {
            BlockUpdateEvent blockUpdateEvent = new BlockUpdateEvent.Pre();
            blockUpdateEvent.getUpdatedBlocks().add(Pair.of(
                    ((ClientboundBlockUpdatePacket) packet).getPos(),
                    ((ClientboundBlockUpdatePacket) packet).getBlockState()));
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(blockUpdateEvent);
        } else if (packet instanceof ClientboundSectionBlocksUpdatePacket) {
            BlockUpdateEvent blockUpdateEvent = new BlockUpdateEvent.Pre();
            ((ClientboundSectionBlocksUpdatePacket) packet).runUpdates((pos, state) -> blockUpdateEvent.getUpdatedBlocks().add(Pair.of(pos.immutable(), state)));
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(blockUpdateEvent);
        } else if (packet instanceof ClientboundSetObjectivePacket) {
            ClientboundSetObjectivePacket objectivePkt = (ClientboundSetObjectivePacket) packet;
            if (objectivePkt.getMethod() == ClientboundSetObjectivePacket.METHOD_CHANGE) {
                Objective objective = ScoreboardManager.INSTANCE.getObjective(objectivePkt.getObjectiveName());
                if (objective != null) {
                    objective.setDisplayName(copy(objectivePkt.getDisplayName()));
                    objective.setDisplayType(objectivePkt.getRenderType());
                    objective.setNumberFormat(objectivePkt.getNumberFormat().orElse(null));
                }
            } else if (objectivePkt.getMethod() == ClientboundSetObjectivePacket.METHOD_REMOVE) {
                ScoreboardManager.INSTANCE.removeObjective(objectivePkt.getObjectiveName());
            } else if (objectivePkt.getMethod() == ClientboundSetObjectivePacket.METHOD_ADD) {
                Objective objective = new Objective(objectivePkt.getObjectiveName());
                objective.setDisplayName(copy(objectivePkt.getDisplayName()));
                objective.setDisplayType(objectivePkt.getRenderType());
                objective.setNumberFormat(objectivePkt.getNumberFormat().orElse(null));
                ScoreboardManager.INSTANCE.addObjective(objective);
            }
        } else if (packet instanceof ClientboundSetScorePacket) {
            ClientboundSetScorePacket score = (ClientboundSetScorePacket) packet;
            Objective objective = ScoreboardManager.INSTANCE.getObjective(score.objectiveName());
            if (objective != null) {
                objective.updateScore(score.owner(), score.score(), copy(score.display().orElse(null)), score.numberFormat().orElse(null));
            }
        } else if (packet instanceof ClientboundResetScorePacket) {
            ClientboundResetScorePacket reset = (ClientboundResetScorePacket) packet;
            if (reset.objectiveName() == null) {
                ScoreboardManager.INSTANCE.removeScoreFromAll(reset.owner());
            } else {
                Objective objective = ScoreboardManager.INSTANCE.getObjective(reset.objectiveName());
                if (objective != null) objective.removeScore(reset.owner());
            }
        } else if (packet instanceof ClientboundSetDisplayObjectivePacket) {
            ClientboundSetDisplayObjectivePacket board = (ClientboundSetDisplayObjectivePacket) packet;
            ScoreboardManager.INSTANCE.displayScoreboard(board.getSlot().id(), board.getObjectiveName());
        } else if (packet instanceof ClientboundSetPlayerTeamPacket) {
            ClientboundSetPlayerTeamPacket pkt = (ClientboundSetPlayerTeamPacket) packet;
            if (pkt.getTeamAction() == ClientboundSetPlayerTeamPacket.Action.ADD) {
                // CREATE
                Team team = new Team(pkt.getName());
                if (pkt.getParameters().isPresent()) {
                    ClientboundSetPlayerTeamPacket.Parameters parameters = pkt.getParameters().get();
                    team.setDisplayName(copy(parameters.displayName()));
                    team.setPrefix(copy(parameters.playerPrefix()));
                    team.setSuffix(copy(parameters.playerSuffix()));
                    team.setNameTagVisibility(NameTagVisibility.of(parameters.nameTagVisibility().getSerializedName()));
                    team.setColor(parameters.color());
                }

                for (String player : pkt.getPlayers()) {
                    team.addTeamMember(player);
                }

                TeamManager.INSTANCE.createTeam(team);
            } else if (pkt.getTeamAction() == ClientboundSetPlayerTeamPacket.Action.REMOVE) {
                // REMOVE
                TeamManager.INSTANCE.removeTeam(pkt.getName());
            } else if (pkt.getParameters().isPresent()) {
                // UPDATE
                Team team = TeamManager.INSTANCE.getTeamByName(pkt.getName());
                if (team != null) {
                    ClientboundSetPlayerTeamPacket.Parameters parameters = pkt.getParameters().get();
                    team.setDisplayName(copy(parameters.displayName()));
                    team.setPrefix(copy(parameters.playerPrefix()));
                    team.setSuffix(copy(parameters.playerSuffix()));
                    team.setNameTagVisibility(NameTagVisibility.of(parameters.nameTagVisibility().getSerializedName()));
                    team.setColor(parameters.color());
                }
            } else if (pkt.getPlayerAction() == ClientboundSetPlayerTeamPacket.Action.ADD) {
                // PLAYER UPDATE
                Team team = TeamManager.INSTANCE.getTeamByName(pkt.getName());
                if (team != null) {
                    for (String player : pkt.getPlayers()) {
                        team.addTeamMember(player);
                    }
                }
            } else if (pkt.getPlayerAction() == ClientboundSetPlayerTeamPacket.Action.REMOVE) {
                // PLAYER REMOVE
                Team team = TeamManager.INSTANCE.getTeamByName(pkt.getName());
                if (team != null) {
                    for (String player : pkt.getPlayers()) {
                        team.removeTeamMember(player);
                    }
                }
            }
        }  else if (packet instanceof ClientboundPlayerInfoUpdatePacket) {
            ClientboundPlayerInfoUpdatePacket pkt = (ClientboundPlayerInfoUpdatePacket) packet;
            EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions = pkt.actions();
            for (ClientboundPlayerInfoUpdatePacket.Entry entry : pkt.entries()) {
                if (actions.contains(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER)) {
                    TabListEntry tabListEntry = new TabListEntry(entry.profile(), entry.gameMode());
                    tabListEntry.setPing(entry.latency());
                    tabListEntry.setDisplayName(copy(entry.displayName()));
                    TabList.INSTANCE.updateEntry(tabListEntry);
                    continue;
                }
                TabListEntry existing = TabList.INSTANCE.getEntry(entry.profileId());
                if (existing == null) continue;
                if (actions.contains(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LATENCY)) {
                    existing.setPing(entry.latency());
                }
                if (actions.contains(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME)) {
                    existing.setDisplayName(copy(entry.displayName()));
                }
                if (actions.contains(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_GAME_MODE)) {
                    TabListEntry neu = new TabListEntry(existing.getGameProfile(), entry.gameMode());
                    neu.setPing(existing.getPing());
                    neu.setDisplayName(existing.getDisplayName());

                    TabList.INSTANCE.updateEntry(neu);
                }
            }
        } else if (packet instanceof ClientboundBossEventPacket) {
            ((ClientboundBossEventPacket) packet).dispatch(new ClientboundBossEventPacket.Handler() {
                @Override
                public void add(UUID id, Component name, float progress, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay, boolean darkenScreen, boolean playMusic, boolean createWorldFog) {
                    BossBar bossBar = new BossBar(id);
                    bossBar.setName(copy(name));
                    bossBar.setProgress(progress);
                    BossBarManager.INSTANCE.addBossBar(bossBar);
                }

                @Override
                public void remove(UUID id) {
                    BossBarManager.INSTANCE.removeBossBar(id);
                }

                @Override
                public void updateProgress(UUID id, float progress) {
                    BossBar bossBar = BossBarManager.INSTANCE.getBossBar(id);
                    if (bossBar != null) bossBar.setProgress(progress);
                }

                @Override
                public void updateName(UUID id, Component name) {
                    BossBar bossBar = BossBarManager.INSTANCE.getBossBar(id);
                    if (bossBar != null) bossBar.setName(copy(name));
                }
            });
        } else if (packet instanceof ClientboundPlayerInfoRemovePacket) {
            for (UUID profileId : ((ClientboundPlayerInfoRemovePacket) packet).profileIds()) {
                TabList.INSTANCE.removeEntry(profileId);
            }
        } else if (packet instanceof ClientboundRemoveEntitiesPacket) {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new EntityExitWorldEvent(((ClientboundRemoveEntitiesPacket) packet).getEntityIds().toIntArray()));
        } else if (packet instanceof ClientboundTakeItemEntityPacket) {
            DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new ItemPickupEvent(((ClientboundTakeItemEntityPacket) packet).getItemId(), ((ClientboundTakeItemEntityPacket) packet).getPlayerId()));
        }
    }
}
