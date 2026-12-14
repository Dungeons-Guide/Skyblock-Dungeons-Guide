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
import kr.syeyoung.dungeonsguide.launcher.LoaderInfo;
import kr.syeyoung.dungeonsguide.launcher.consent.ConsentManager;
import kr.syeyoung.dungeonsguide.launcher2.gui.screen.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.VersionInfo;
import kr.syeyoung.dungeonsguide.mod.config.types.TCBoolean;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Scaler;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public class FeatureCollectDiagnostics extends SimpleFeature {
    private final Map<String, Long> lastSent = new HashMap<>();
    public FeatureCollectDiagnostics() {
        super("Misc", "Collect Error Logs", "Enable to allow sending mod errors to developers server\n\nThis option sends Stacktraces to developers server\n\nDisable to opt out of it", "misc.diagnostics_logcollection", false);
        addParameter("prompted", new FeatureParameter<Boolean>("prompted", "Was this prompted?", "Did this feature prompt for user apporval yet?", false, TCBoolean.INSTANCE));
    }

    public class WidgetUserApproval extends AnnotatedImportOnlyWidget {
        public WidgetUserApproval() {
            super(Identifier.parse("dungeonsguide:gui/collect_diagnostic_approval.gui"));
        }

        @On(functionName = "approve")
        public void onApprove() {
            FeatureCollectDiagnostics.this.<Boolean>getParameter("prompted").setValue(true);
            FeatureCollectDiagnostics.this.setEnabled(true);
            Minecraft.getInstance().gui.setScreen(null);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        @On(functionName = "deny")
        public void onDeny() {
            FeatureCollectDiagnostics.this.<Boolean>getParameter("prompted").setValue(true);
            FeatureCollectDiagnostics.this.setEnabled(false);
            Minecraft.getInstance().gui.setScreen(null);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    @Override
    public void loadConfig(JsonObject jsonObject) {
        super.loadConfig(jsonObject);
    }

    @Override
    public void init() {
        if (!this.<Boolean>getParameter("prompted").getValue()) {
            Scaler scaler = new Scaler();
            scaler.scale.setValue((double) Minecraft.getInstance().getWindow().getGuiScale());
            scaler.child.setValue(new WidgetUserApproval());
            GuiDisplayer.INSTANCE.displayGui(new GuiScreenAdapter(scaler, null, false));
        }
    }

    public static final Executor executorService = Executors
            .newSingleThreadExecutor(new ThreadFactoryBuilder()
                    .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
                    .setNameFormat("DG-Error-Reporter-%d").build());

    public static void queueSendLogAsync(Throwable t) {
        executorService.execute(() -> FeatureRegistry.COLLECT_ERRORS.sendLogActually(t));
    }

    /** Sentry project dg-mod through api.dungeons.guide/v3/telemetry; off when the build has no SENTRY_DSN. */
    private void sendLogActually(Throwable t) {
        if (!isEnabled()) return;
        if (VersionInfo.SENTRY_DSN.isEmpty()) return;
        if (!ConsentManager.getInstance().hasAccepted(ConsentManager.PRIVACY, ConsentManager.PRIVACY_VERSION)) return;

        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String trace = sw.toString();
        if (lastSent.getOrDefault(trace, 0L) + 60*1000 > System.currentTimeMillis()) { // don't send same thing for 1m
            return;
        }
        lastSent.put(trace, System.currentTimeMillis());

        if (!Sentry.isEnabled()) {
            LoaderInfo loaderInfo = LoaderInfo.current();
            Sentry.init(options -> {
                options.setDsn(VersionInfo.SENTRY_DSN);
                options.setRelease("dungeonsguide@" + VersionInfo.VERSION);
                options.setEnvironment(loaderInfo != null && loaderInfo.branch() != null ? loaderInfo.branch() : VersionInfo.BRANCH);
                options.setSendDefaultPii(false);
                options.setEnableUncaughtExceptionHandler(false);
                options.setTag("minecraft", FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString());
                options.setTag("source", loaderInfo != null ? loaderInfo.source() : "mods");
            });
        }
        Sentry.captureException(t);
    }
}
