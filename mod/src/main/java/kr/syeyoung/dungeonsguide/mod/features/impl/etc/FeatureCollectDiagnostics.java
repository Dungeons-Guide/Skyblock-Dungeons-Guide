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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc;


import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.gson.JsonObject;
import io.sentry.Sentry;
import kr.syeyoung.dungeonsguide.loader.api.LoaderSettings;
import kr.syeyoung.dungeonsguide.mod.online.update.LoaderInfo;
import kr.syeyoung.dungeonsguide.mod.online.privacy.ConsentManager;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.online.update.VersionInfo;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.config.types.TCBoolean;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class FeatureCollectDiagnostics extends SimpleFeature {
    private final Map<String, Long> lastSent = new HashMap<>();
    public FeatureCollectDiagnostics() {
        super("Privacy", "Error reports", "Send reports to Dungeons Guide when something goes wrong", "misc.diagnostics_logcollection", true);
        addParameter("prompted", new FeatureParameter<Boolean>("prompted", "Was this prompted?", "Did the first launch privacy screen show this yet?", false, TCBoolean.INSTANCE));
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        ConsentManager.getInstance().set(ConsentManager.DIAGNOSTICS, enabled ? ConsentManager.DIAGNOSTICS_VERSION : 0);
        if (!FabricLoader.getInstance().isModLoaded("dungeonsguide_loader") || LoaderSettings.getInstance() == null) return;
        LoaderSettings.getInstance().setDiagnostics(enabled);
    }

    @Override
    public JsonObject saveConfig() {
        if (FabricLoader.getInstance().isModLoaded("dungeonsguide_loader") && LoaderSettings.getInstance() != null)
            LoaderSettings.getInstance().save();
        return super.saveConfig();
    }

    @Override
    public void init() {
        if (!VersionInfo.SENTRY_DSN.isEmpty()) {
            LoaderInfo loaderInfo = LoaderInfo.current();
            Sentry.init(options -> {
                options.setDsn(VersionInfo.SENTRY_DSN);
                options.setRelease("dungeonsguide@" + VersionInfo.VERSION);
                options.setEnvironment(loaderInfo != null && loaderInfo.branch() != null ? loaderInfo.branch() : VersionInfo.BRANCH);
                options.setSendDefaultPii(false);
                options.setAttachServerName(false);
                options.setEnableUncaughtExceptionHandler(false);
                options.setEnableAutoSessionTracking(false);
                options.setTag("minecraft", FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString());
                options.setTag("source", loaderInfo != null ? loaderInfo.source() : "mods");
                Map<String, String> mods = new HashMap<>();
                for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                    String id = mod.getMetadata().getId();
                    String version = mod.getMetadata().getVersion().getFriendlyString();
                    mods.put(id, version);
                    if (mod.getContainingMod().isEmpty() && !"builtin".equals(mod.getMetadata().getType())) {
                        String key = "mod." + id;
                        options.setTag(key.length() > 32 ? key.substring(0, 32) : key, version.length() > 200 ? version.substring(0, 200) : version);
                    }
                }
                options.setBeforeSend((event, hint) -> {
                    mods.forEach(event::setModule);
                    return event;
                });
            });
        }
    }

    public static final Executor executorService = Executors
            .newSingleThreadExecutor(new ThreadFactoryBuilder()
                    .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
                    .setNameFormat("DG-Error-Reporter-%d").build());

    public static void queueSendLogAsync(Throwable t) {
        executorService.execute(() -> FeatureRegistry.COLLECT_ERRORS.sendLogActually(t));
    }

    private void sendLogActually(Throwable t) {
        if (!isEnabled()) return;
        if (!Sentry.isEnabled()) return;

        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String trace = sw.toString();
        if (lastSent.getOrDefault(trace, 0L) + 60*1000 > System.currentTimeMillis()) { // don't send same thing for 1m
            return;
        }
        lastSent.put(trace, System.currentTimeMillis());

        Sentry.captureException(t);
    }
}
