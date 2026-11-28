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

package kr.syeyoung.dungeonsguide.mod.party;

import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatch;
import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MessageMatcher {
    private static final String[] GROUPS = {"p0", "p1", "p2"};

    private final List<ComponentMatcher> matchers = new ArrayList<>();
    private final List<boolean[]> hasGroup = new ArrayList<>();

    public MessageMatcher(List<String> patterns) {
        for (String pattern : patterns) {
            matchers.add(ComponentMatcher.compile(pattern));
            boolean[] groups = new boolean[GROUPS.length];
            for (int g = 0; g < GROUPS.length; g++) groups[g] = pattern.contains("(?<" + GROUPS[g] + ">");
            hasGroup.add(groups);
        }
    }

    public boolean match(Component message, Map<String, String> matchGroups) {
        if (matchGroups != null)
            matchGroups.clear();
        for (int i = 0; i < matchers.size(); i++) {
            ComponentMatch match = matchers.get(i).match(message);
            if (match == null) continue;
            if (matchGroups != null) {
                boolean[] groups = hasGroup.get(i);
                for (int g = 0; g < GROUPS.length; g++) {
                    if (groups[g]) matchGroups.put(String.valueOf(g), match.group(GROUPS[g]));
                }
            }
            return true;
        }
        return false;
    }
}
