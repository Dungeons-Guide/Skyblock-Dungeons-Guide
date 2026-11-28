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
import kr.syeyoung.dungeonsguide.mod.party.PartyManager;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ChatDetectorPartyMessages implements IChatDetector {
    private static final ComponentMatcher ALL_INVITE_ON = ComponentMatcher.compile("§aenabled All Invite$");
    private static final ComponentMatcher ALL_INVITE_OFF = ComponentMatcher.compile("§cdisabled All Invite$");
    private static final ComponentMatcher JOINED_PARTY = ComponentMatcher.compile("§ejoined the party\\.$");
    private static final ComponentMatcher REMOVED = ComponentMatcher.compile("§ehas been removed from the party\\.$");
    private static final ComponentMatcher LEFT_PARTY = ComponentMatcher.compile("§ehas left the party\\.$");
    private static final ComponentMatcher INVITE_SENT = ComponentMatcher.compile("§e They have §c60 §eseconds to accept\\.$");
    private static final ComponentMatcher TRANSFERRED = ComponentMatcher.compile("^§eThe party was transferred to ");
    private static final ComponentMatcher TRANSFERRED_LEFT = ComponentMatcher.compile("§eleft$");
    private static final ComponentMatcher TO_LEADER = ComponentMatcher.compile("§eto Party Leader$");
    private static final ComponentMatcher TO_MODERATOR = ComponentMatcher.compile("§eto Party Moderator$");
    private static final ComponentMatcher TO_MEMBER = ComponentMatcher.compile("§eto Party Member$");
    private static final ComponentMatcher YOU_JOINED = ComponentMatcher.compile("^§eYou have joined ");
    private static final ComponentMatcher PARTYING_WITH = ComponentMatcher.compile("^§eYou'll be partying with: ");
    private static final ComponentMatcher DUNGEON_GROUP_JOIN = ComponentMatcher.compile("§ejoined the dungeon group! \\(§b");

    @Override
    public List<ReplacementContext> getReplacementContext(Component chatComponent) {
        String strip = TextUtils.getVisibleText(chatComponent);

        List<ReplacementContext> detectors = new ArrayList<>();
        if (ALL_INVITE_ON.matches(chatComponent) || ALL_INVITE_OFF.matches(chatComponent) || JOINED_PARTY.matches(chatComponent) || REMOVED.matches(chatComponent) || LEFT_PARTY.matches(chatComponent)) {
            String username = null;
            for (String s : strip.split(" ")) {
                if (s.startsWith("[")) continue;
                username = s;
                break;
            }
            if (username != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(username), username, null
                ));
        } else if (INVITE_SENT.matches(chatComponent)) {
            String username = null;
            for (String s : strip.split(" ")) {
                if (s.startsWith("[")) continue;
                username = s;
                break;
            }
            if (username != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(username), username, null
                ));
            username = null;
            for (String s : strip.substring(strip.indexOf("invited ")+8).split(" ")) {
                if (s.startsWith("[")) continue;
                username = s;
                break;
            }
            if (username != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(username), username, null
                ));
        } else if (TRANSFERRED.matches(chatComponent)) {
            String[] messageSplit = strip.substring("The party was transferred to ".length()).split(" ");
            String newLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                newLeader = s;
                break;
            }
            String oldLeader;
            if (TRANSFERRED_LEFT.matches(chatComponent)) {
                oldLeader = messageSplit[messageSplit.length - 2];
            } else {
                oldLeader = messageSplit[messageSplit.length - 1];
            }

            if (oldLeader != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(oldLeader), oldLeader, null
                ));
            if (newLeader != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(newLeader), newLeader, null
                ));
        } else if (TO_LEADER.matches(chatComponent)) {
            String[] messageSplit = strip.split(" ");
            String oldLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                oldLeader = s;
                break;
            }
            messageSplit = strip.substring(strip.indexOf("has promoted") + 13).split(" ");
            String newLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                newLeader = s;
                break;
            }
            if (oldLeader != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(oldLeader), oldLeader, null
                ));
            if (newLeader != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(newLeader), newLeader, null
                ));
        } else if (TO_MODERATOR.matches(chatComponent)) {
            String[] messageSplit = strip.split(" ");
            String oldLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                oldLeader = s;
                break;
            }
            messageSplit = strip.substring(strip.indexOf("has promoted") + 13).split(" ");
            String newModerator = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                newModerator = s;
                break;
            }
            if (oldLeader != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(oldLeader), oldLeader, null
                ));
            if (newModerator != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(newModerator), newModerator, null
                ));

        } else if (TO_MEMBER.matches(chatComponent)) {
            String[] messageSplit = strip.split(" ");
            String oldLeader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                oldLeader = s;
                break;
            }
            messageSplit = strip.substring(strip.indexOf("has demoted") + 12).split(" ");
            String newMember = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                newMember = s;
                break;
            }
            if (oldLeader != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(oldLeader), oldLeader, null
                ));
            if (newMember != null)
                detectors.add(new ReplacementContext(
                        strip.indexOf(newMember), newMember, null
                ));

        } else if (YOU_JOINED.matches(chatComponent)) {
            String[] messageSplit = strip.split(" ");
            String leader = null;
            for (String s : messageSplit) {
                if (s.startsWith("[")) continue;
                leader = s;
                break;
            }
            if (leader == null) return null;
            String username = leader.substring(0, leader.length()-2);
            detectors.add(new ReplacementContext(
                    strip.indexOf(username), username, null
            ));
        } else if (PARTYING_WITH.matches(chatComponent)) {
            String[] players = strip.split(" ");
            for (String player : players) {
                if (player.startsWith("[")) continue;
                // player
                detectors.add(new ReplacementContext(
                        strip.indexOf(player), player, null
                ));
            }
        } else if (DUNGEON_GROUP_JOIN.matches(chatComponent)) {
            String username = strip.split(" ")[3];
            detectors.add(new ReplacementContext(
                    strip.indexOf(username), username, null
            ));
        }
        return detectors;
    }
}
