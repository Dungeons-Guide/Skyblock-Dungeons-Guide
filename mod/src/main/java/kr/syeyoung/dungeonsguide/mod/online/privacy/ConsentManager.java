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

package kr.syeyoung.dungeonsguide.mod.online.privacy;

import kr.syeyoung.dungeonsguide.mod.events.impl.ConsentChangedEvent;
import kr.syeyoung.dungeonsguide.mod.events.FabricEventBridge;
import net.minecraft.client.Minecraft;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class ConsentManager {
    public static final String ONLINE = "online";
    public static final int ONLINE_VERSION = 1;
    public static final String DIAGNOSTICS = "diagnostics";
    public static final int DIAGNOSTICS_VERSION = 1;

    private static ConsentManager INSTANCE;
    public static ConsentManager getInstance() {
        if (INSTANCE == null) INSTANCE = new ConsentManager();
        return INSTANCE;
    }

    // accepted version per document, 0 when turned off; set by the features that own each choice
    private final Map<String, Integer> accepted = new TreeMap<>();

    public synchronized Map<String, Integer> getAccepted() {
        return accepted.entrySet().stream().filter(e -> e.getValue() > 0).collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public synchronized boolean hasAccepted(String document, int version) {
        return accepted.getOrDefault(document, 0) >= version;
    }

    public synchronized String header() {
        String header = getAccepted().entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(","));
        return header.isEmpty() ? null : header;
    }

    public void set(String document, int version) {
        synchronized (this) {
            Integer previous = accepted.put(document, version);
            if (previous != null && previous == version) return;
        }
        Minecraft.getInstance().execute(() -> FabricEventBridge.fire(new ConsentChangedEvent()));
    }
}
