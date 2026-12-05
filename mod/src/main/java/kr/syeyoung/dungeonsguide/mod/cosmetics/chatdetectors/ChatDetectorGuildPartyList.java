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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ChatDetectorGuildPartyList implements IChatDetector {
    private static final ComponentMatcher OFFLINE_SPACED = ComponentMatcher.compile("§c ● ");
    private static final ComponentMatcher ONLINE_SPACED = ComponentMatcher.compile("§a ● ");
    private static final ComponentMatcher OFFLINE = ComponentMatcher.compile("§c●");
    private static final ComponentMatcher ONLINE = ComponentMatcher.compile("§a●");

    @Override
    public List<ReplacementContext> getReplacementContext(Component chatComponent) {
        if (!(OFFLINE_SPACED.matches(chatComponent) || ONLINE_SPACED.matches(chatComponent) ||
                OFFLINE.matches(chatComponent) || ONLINE.matches(chatComponent))) {
            return null;
        }
        String strip = TextUtils.getVisibleText(chatComponent);

        List<String> players = new ArrayList<>();
        String[] words = strip.split(" ");
        for (int i = 0; i < words.length; i++) {
            String s = words[i];
            if (s.isEmpty() || s.startsWith("[") || s.endsWith(":")) continue;
            if (s.endsWith("●") && s.length() > 1) {
                players.add(s.substring(0, s.length() - 1));
                continue;
            }
            if (s.contains("●")) continue;
            if (i + 1 < words.length && words[i + 1].startsWith("●")) players.add(s);
        }

        return players.stream().map(a -> new ReplacementContext(
                strip.indexOf(a), a, null
        )).collect(Collectors.toList());
    }
}
