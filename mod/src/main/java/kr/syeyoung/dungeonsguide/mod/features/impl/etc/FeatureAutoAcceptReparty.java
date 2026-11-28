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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc;


import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.SkyblockStatus;
import kr.syeyoung.dungeonsguide.mod.chat.ChatProcessor;
import kr.syeyoung.dungeonsguide.mod.events.annotations.DGEventHandler;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChatReceivedEvent;

public class FeatureAutoAcceptReparty extends SimpleFeature {
    public FeatureAutoAcceptReparty() {
        super("Dungeon Party.Reparty", "Auto accept reparty", "Automatically accept reparty", "qol.autoacceptreparty", true);
    }
    private static final ComponentMatcher DISBANDED = ComponentMatcher.compile("§ehas disbanded the party!$");
    private static final ComponentMatcher INVITED = ComponentMatcher.compile("§ehas invited you to join their party!");

    private String lastDisband;

    @DGEventHandler(triggerOutOfSkyblock = true)
    public void onChat(ChatReceivedEvent clientChatReceivedEvent) {
        if (DISBANDED.matches(clientChatReceivedEvent.message)) {
            lastDisband = null;
            String[] texts = TextUtils.getVisibleText(clientChatReceivedEvent.message).split(" ");
            for (String s : texts) {
                if (s.isEmpty()) continue;
                if (s.startsWith("[")) continue;
                if (s.equalsIgnoreCase("has")) break;
                lastDisband = s;
                break;
            }
        } else if (INVITED.matches(clientChatReceivedEvent.message)) {
            String[] texts = TextUtils.getVisibleText(clientChatReceivedEvent.message).split("\\s+");
            boolean equals = false;
            for (String s : texts) {
                if (s.isEmpty()) continue;
                if (s.startsWith("[")) continue;
                if (s.equalsIgnoreCase("has")) continue;
                if (s.equalsIgnoreCase(lastDisband)) {
                    equals = true;
                    break;
                }
            }

            if (equals && isEnabled()) {
                ChatProcessor.INSTANCE.addToChatQueue("/p accept " + lastDisband, () -> {}, true);
                lastDisband = null;
            }
        }
    }
}
