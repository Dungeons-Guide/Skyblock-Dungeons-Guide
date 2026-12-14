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

package kr.syeyoung.dungeonsguide.mod.wsresource;

import kr.syeyoung.dungeonsguide.mod.VersionInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Small values from the public Dungeons-Guide/resources repo, served at resources.dungeons.guide by file name. */
public class StaticResourceCache {
    public static final StaticResourceCache INSTANCE = new StaticResourceCache();
    private static final Logger logger = LogManager.getLogger("StaticResourceCache");
    public static final String URL = "https://resources.dungeons.guide/";

    private final Map<String, CompletableFuture<StaticResource>> staticResourceRequest = new ConcurrentHashMap<>();

    public void purgeCache() {
        staticResourceRequest.clear();
    }

    public CompletableFuture<StaticResource> getResource(String file) {
        return staticResourceRequest.computeIfAbsent(file, key -> CompletableFuture.supplyAsync(() -> {
            StaticResource staticResource = new StaticResource();
            staticResource.setResourceID(key);
            try {
                HttpURLConnection connection = (HttpURLConnection) URI.create(URL + key).toURL().openConnection();
                connection.setRequestProperty("User-Agent", "DungeonsGuide/" + VersionInfo.VERSION);
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(5000);
                try (InputStream in = connection.getInputStream()) {
                    staticResource.setValue(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                    staticResource.setExists(true);
                }
            } catch (FileNotFoundException e) {
                staticResource.setExists(false);
            } catch (IOException e) {
                logger.error("Failed to fetch {}", key, e);
                staticResourceRequest.remove(key);
                throw new IllegalStateException("Failed to fetch " + key, e);
            }
            return staticResource;
        }));
    }

    public static final String BONUS_SCORE = "bonus-score.txt";
    public static final String TRIVIA_ANSWERS = "trivia-answers.json";
}
