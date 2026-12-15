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

package kr.syeyoung.dungeonsguide.mod.config;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.PathfindPresetRegistry;
import kr.syeyoung.dungeonsguide.mod.features.AbstractFeature;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDiagnostics;

import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Config {
    public static JsonObject configuration;

    public static File f;

    private static final ExecutorService configSaver = Executors.newSingleThreadExecutor(new ThreadFactoryBuilder()
            .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
            .setNameFormat("DG-ConfigSaver-%d").build());


    public static void loadConfig(File f) throws IOException {
        try {
            configuration = (JsonObject) new JsonParser().parse(new InputStreamReader(new FileInputStream(Config.f = f == null ? Config.f : f)));
        } catch (Exception e) {
            configuration = new JsonObject();
        }
        for (AbstractFeature feature : FeatureRegistry.getFeatureList()) {
            JsonObject object = configuration.getAsJsonObject(feature.getKey());
            if (object != null) feature.loadConfig(object);
        }

        saveConfig();
    }

    public static void cleanup() {
        scheduleConfigSave();
        configSaver.shutdown();
        try {
            configSaver.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void scheduleConfigSave() {
        if (configSaver.isShutdown()) return;
        configSaver.execute(() -> {
            try {
                Config.saveConfig();
            } catch (IOException e) {
                FeatureCollectDiagnostics.queueSendLogAsync(e);
                e.printStackTrace();
            }
        });
    }

    public static void saveConfig() throws IOException {
        for (AbstractFeature feature : FeatureRegistry.getFeatureList()) {
            JsonObject object = feature.saveConfig();
            configuration.add(feature.getKey(), object);
        }

        String str = new Gson().toJson(configuration);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(f);
            BufferedWriter bos = new BufferedWriter(new OutputStreamWriter(fos));
            bos.write(str);
            bos.flush();
        } finally {
            fos.close();
        }


        PathfindPresetRegistry.getINSTANCE().saveAll();
    }
}
