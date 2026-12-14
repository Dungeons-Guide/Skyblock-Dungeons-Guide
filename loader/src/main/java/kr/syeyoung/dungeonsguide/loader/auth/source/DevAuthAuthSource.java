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

package kr.syeyoung.dungeonsguide.loader.auth.source;

import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import me.djtheredstoner.devauth.fabric.FabricBootstrap;

import java.util.UUID;

public class DevAuthAuthSource implements IAuthSource {
    private final ArgumentAuthSource processed;

    public DevAuthAuthSource(String[] args) {
        processed = new ArgumentAuthSource(FabricBootstrap.getDevAuth().processArguments(args));
    }

    @Override
    public UUID profileId() {
        return processed.profileId();
    }

    @Override
    public String username() {
        return processed.username();
    }

    @Override
    public String accessToken() {
        return processed.accessToken();
    }

    @Override
    public YggdrasilAuthenticationService authenticationService() {
        return processed.authenticationService();
    }

    @Override
    public String sourceName() {
        return "devauth";
    }
}
