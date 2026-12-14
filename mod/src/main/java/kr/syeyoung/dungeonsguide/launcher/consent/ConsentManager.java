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

package kr.syeyoung.dungeonsguide.launcher.consent;

import kr.syeyoung.dungeonsguide.launcher.events.ConsentChangedEvent;
import kr.syeyoung.dungeonsguide.launcher2.FabricEventBridge;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.json.JSONObject;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** The policy versions the player accepted, kept on this computer and sent with every request (v3 has no consent on the server). */
public class ConsentManager {
    public static final String PRIVACY = "privacy";
    public static final int PRIVACY_VERSION = 1;

    private static ConsentManager INSTANCE;
    public static ConsentManager getInstance() {
        if (INSTANCE == null) INSTANCE = new ConsentManager();
        return INSTANCE;
    }

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("dungeonsguide").resolve("consent.json");
    private final Map<String, Integer> accepted = new TreeMap<>();

    private ConsentManager() {
        if (!Files.exists(file)) return;
        try {
            JSONObject json = new JSONObject(Files.readString(file, StandardCharsets.UTF_8));
            for (String document : json.keySet())
                accepted.put(document, json.getInt(document));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public synchronized Map<String, Integer> getAccepted() {
        return Map.copyOf(accepted);
    }

    public synchronized boolean hasAccepted(String document, int version) {
        return accepted.getOrDefault(document, 0) >= version;
    }

    /** X-DG-Consent: {@code document=version,...}, or null when nothing is accepted. */
    public synchronized String header() {
        if (accepted.isEmpty()) return null;
        return accepted.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(","));
    }

    public void accept(String document, int version) {
        synchronized (this) {
            accepted.put(document, version);
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, new JSONObject(accepted).toString(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        Minecraft.getInstance().execute(() -> FabricEventBridge.fire(new ConsentChangedEvent()));
    }
}
