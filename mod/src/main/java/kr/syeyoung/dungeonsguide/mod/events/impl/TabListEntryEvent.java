/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2026  cyoung06 (syeyoung)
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
package kr.syeyoung.dungeonsguide.mod.events.impl;

import kr.syeyoung.dungeonsguide.mod.events.DGEvent;
import lombok.Getter;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

import java.util.EnumSet;
import java.util.List;

public abstract class TabListEntryEvent extends DGEvent {
    public static class Add extends TabListEntryEvent {
        @Getter
        private final List<PlayerInfo> playerInfos;

        public Add(List<PlayerInfo> playerInfos) {
            this.playerInfos = playerInfos;
        }
    }

    public static class Remove extends TabListEntryEvent {
        @Getter
        private final PlayerInfo playerInfo;

        public Remove(PlayerInfo playerInfo) {
            this.playerInfo = playerInfo;
        }
    }

    public static class Update extends TabListEntryEvent {
        @Getter
        private final PlayerInfo playerInfo;
        @Getter
        private final EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions;

        public Update(PlayerInfo playerInfo, EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions) {
            this.playerInfo = playerInfo;
            this.actions = actions;
        }
    }
}
