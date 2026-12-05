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

import com.mojang.util.UndashedUuid;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import kr.syeyoung.dungeonsguide.loader.exceptions.auth.AuthenticationUnavailableException;

import java.util.UUID;

public class ArgumentAuthSource implements IAuthSource {
    private final UUID profileId;
    private final String username;
    private final String accessToken;

    public ArgumentAuthSource(String[] args) {
        OptionParser parser = new OptionParser();
        parser.allowsUnrecognizedOptions();
        OptionSpec<String> uuid = parser.accepts("uuid").withRequiredArg();
        OptionSpec<String> username = parser.accepts("username").withRequiredArg();
        OptionSpec<String> accessToken = parser.accepts("accessToken").withRequiredArg();
        OptionSet options = parser.parse(args);
        if (!options.has(uuid) || !options.has(username) || !options.has(accessToken)) throw new AuthenticationUnavailableException("The launch arguments have no --uuid, --username or --accessToken");
        this.profileId = UndashedUuid.fromStringLenient(options.valueOf(uuid));
        this.username = options.valueOf(username);
        this.accessToken = options.valueOf(accessToken);
    }

    @Override
    public UUID profileId() {
        return profileId;
    }

    @Override
    public String username() {
        return username;
    }

    @Override
    public String accessToken() {
        return accessToken;
    }

    @Override
    public String sourceName() {
        return "argument";
    }
}
