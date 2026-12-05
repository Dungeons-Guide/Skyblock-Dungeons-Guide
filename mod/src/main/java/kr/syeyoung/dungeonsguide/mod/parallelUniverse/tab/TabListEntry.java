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

package kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab;

import com.mojang.authlib.GameProfile;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.Team;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.teams.TeamManager;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.GameType;

@RequiredArgsConstructor
public class TabListEntry {
    @Getter
    private final GameProfile gameProfile;
    // properties?
    @Getter @Setter
    private final GameType gameMode;
    @Getter @Setter
    private int ping;
    @Getter
    private Component displayName;

    private Component effectiveName;
    private Team effectiveNameTeam;
    private int effectiveNameVersion;

    public void setDisplayName(Component displayName) {
        this.displayName = displayName;
    }

    public Component getEffectiveName() {
        if (displayName != null) return displayName;

        Team team = TeamManager.INSTANCE.getPlayerTeam(gameProfile.name());
        if (effectiveName != null && team == effectiveNameTeam && (team == null || team.getVersion() == effectiveNameVersion)) return effectiveName;

        if (team == null) {
            effectiveName = Component.literal(gameProfile.name());
        } else {
            effectiveName = Component.empty()
                    .append(team.getPrefix() == null ? Component.empty() : team.getPrefix())
                    .append(Component.literal(gameProfile.name()))
                    .append(team.getSuffix() == null ? Component.empty() : team.getSuffix());
        }
        effectiveNameTeam = team;
        effectiveNameVersion = team == null ? 0 : team.getVersion();
        return effectiveName;
    }


    private boolean playerTexturesLoaded = false;
    private PlayerSkin skin;

    public boolean hasLocationSkin() {
        return this.skin != null;
    }

    private static String skinType(PlayerSkin skin) {
        return skin.model() == PlayerModelType.SLIM ? "slim" : "default";
    }

    public String getSkinType() {
        return skinType(this.skin == null ? DefaultPlayerSkin.get(this.gameProfile) : this.skin);
    }

    public Identifier getLocationSkin() {
        if (this.skin == null) {
            this.loadPlayerTextures();
        }
        return (this.skin == null ? DefaultPlayerSkin.get(this.gameProfile) : this.skin).body().texturePath();
    }

    public Identifier getLocationCape() {
        if (this.skin == null) {
            this.loadPlayerTextures();
        }
        return this.skin == null || this.skin.cape() == null ? null : this.skin.cape().texturePath();
    }

    protected void loadPlayerTextures() {
        synchronized(this) {
            if (!this.playerTexturesLoaded) {
                this.playerTexturesLoaded = true;
                Minecraft.getInstance().getSkinManager().get(this.gameProfile).thenAccept(loaded -> loaded.ifPresent(skin -> TabListEntry.this.skin = skin));
            }
        }
    }
}
