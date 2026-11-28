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

package kr.syeyoung.dungeonsguide.mod.cosmetics.chatdetectors;

import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.cosmetics.surgical.ReplacementContext;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;

public class ChatDetectorJoinLeave implements IChatDetector {
    private static final ComponentMatcher FRIEND = ComponentMatcher.compile("^§aFriend > ");
    private static final ComponentMatcher GUILD = ComponentMatcher.compile("^§2Guild > §6");
    private static final ComponentMatcher LEFT = ComponentMatcher.compile("§eleft\\.$");
    private static final ComponentMatcher JOINED = ComponentMatcher.compile("§ejoined\\.$");
    private static final ComponentMatcher LOBBY = ComponentMatcher.compile("§6joined the lobby!$");
    private static final ComponentMatcher LOBBY_ARROWS = ComponentMatcher.compile("§6joined the lobby!§f §a<§c<§b<$");

    @Override
    public List<ReplacementContext> getReplacementContext(Component chatComponent) {
        String strip = TextUtils.getVisibleText(chatComponent);
        if (FRIEND.matches(chatComponent)) {
            if (LEFT.matches(chatComponent) || JOINED.matches(chatComponent)) {
                String username = strip.substring(9, strip.indexOf(' ', 9));
                return Collections.singletonList(new ReplacementContext(
                        9, username, null
                ));
            }
        } else if (GUILD.matches(chatComponent)) {
            if (LEFT.matches(chatComponent) || JOINED.matches(chatComponent)) {
                String username = strip.substring(8, strip.indexOf(' ', 8));
                return Collections.singletonList(new ReplacementContext(
                        8, username, null
                ));
            }
        }  else if (LOBBY.matches(chatComponent)) {
            String[] messageSplit = strip.split(" ");
            String oldLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                oldLeader = s;
                break;
            }
            if (oldLeader != null)
                return Collections.singletonList(new ReplacementContext(
                        strip.indexOf(oldLeader), oldLeader, null
                ));
        } else if (LOBBY_ARROWS.matches(chatComponent)) {
            String[] messageSplit = strip.substring(strip.indexOf(">>>") + 3).trim().split(" ");
            String oldLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                oldLeader = s;
                break;
            }
            if (oldLeader != null)
                return Collections.singletonList(new ReplacementContext(
                        strip.indexOf(oldLeader), oldLeader, null
                ));
        }
        return null;
    }
}
