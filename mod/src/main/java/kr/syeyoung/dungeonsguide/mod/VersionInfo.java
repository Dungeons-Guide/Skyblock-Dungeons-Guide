/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2022  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod;

import kr.syeyoung.dungeonsguide.launcher.LoaderInfo;
import kr.syeyoung.dungeonsguide.launcher.branch.Update;
import kr.syeyoung.dungeonsguide.launcher.branch.UpdateBranch;
import kr.syeyoung.dungeonsguide.launcher.branch.UpdateRetrieverUtil;
import kr.syeyoung.dungeonsguide.launcher.branch.VersionManifest;
import kr.syeyoung.dungeonsguide.launcher2.gui.screen.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDiagnostics;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Scaler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Properties;

public class VersionInfo {
    public static final String VERSION;
    public static final int MANDATORY_VERSION;
    public static final String BRANCH;
    public static final String SENTRY_DSN;

    static {
        int MANDATORY_VERSION1;
        String VERSION1;
        String BRANCH1;
        String SENTRY_DSN1;
        try {
            Properties properties = new Properties();
            properties.load(VersionInfo.class.getResourceAsStream("/versionMeta.properties"));
            VERSION1 = properties.getProperty("VERSION");
            MANDATORY_VERSION1 = Integer.parseInt(properties.getProperty("MANDATORY_VERSION", "0"));
            BRANCH1 = properties.getProperty("BRANCH", "release");
            SENTRY_DSN1 = properties.getProperty("SENTRY_DSN", "");
        } catch (Exception e) {
            FeatureCollectDiagnostics.queueSendLogAsync(e);
            VERSION1 = "unknown";
            MANDATORY_VERSION1 = 0;
            BRANCH1 = "release";
            SENTRY_DSN1 = "";
            e.printStackTrace();
        }
        MANDATORY_VERSION = MANDATORY_VERSION1;
        VERSION = VERSION1;
        BRANCH = BRANCH1;
        SENTRY_DSN = SENTRY_DSN1;
    }

    private static final Logger logger = LogManager.getLogger("OutdatedVersionWarning");
    private static final int PAGE_SIZE = 20;

    public static void checkAndOpen() {
        try {
            LoaderInfo loaderInfo = LoaderInfo.current();
            if (loaderInfo == null && FabricLoader.getInstance().isDevelopmentEnvironment()) return;

            String branch = loaderInfo != null && loaderInfo.branch() != null ? loaderInfo.branch() : BRANCH;
            boolean remote = loaderInfo != null && loaderInfo.source().equals("remote");
            String running = remote ? loaderInfo.version() : VERSION;
            String minecraft = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();

            UpdateBranch updateBranch = UpdateRetrieverUtil.getUpdateBranches().stream().filter(a -> a.key().equals(branch)).findFirst().orElse(null);
            if (updateBranch == null) {
                logger.error("Update branch {} not found", branch);
                return;
            }

            Update latest = null;
            VersionManifest manifest = null;
            Instant before = null;
            while (latest == null) {
                List<Update> updates = UpdateRetrieverUtil.getVersions(branch, PAGE_SIZE, before);
                if (updates.isEmpty()) {
                    logger.info("No fabric build for Minecraft {} on {}", minecraft, branch);
                    return;
                }
                for (Update update : updates) {
                    try {
                        VersionManifest candidate = VersionManifest.of(update.manifest());
                        if (candidate.findJar("fabric", minecraft) == null) continue;
                        latest = update;
                        manifest = candidate;
                        break;
                    } catch (JSONException e) {
                        logger.warn("Skipping {}/{} with an unreadable manifest", branch, update.name(), e);
                    }
                }
                before = updates.get(updates.size() - 1).releasedAt();
            }
            if (latest.name().equals(running)) return;
            logger.info("Update Required!!");

            boolean relaunch = remote && updateBranch.canDownload();
            URI modrinth = relaunch || !manifest.links().containsKey("modrinth") ? null : URI.create(manifest.links().get("modrinth"));
            URI github = relaunch || !manifest.links().containsKey("github") ? null : URI.create(manifest.links().get("github"));
            if (modrinth != null && !("https".equals(modrinth.getScheme()) && "modrinth.com".equals(modrinth.getHost()) && modrinth.getPath() != null && modrinth.getPath().startsWith("/mod/"))) modrinth = null;
            if (github != null && !("https".equals(github.getScheme()) && "github.com".equals(github.getHost()) && github.getPath() != null && github.getPath().startsWith("/Dungeons-Guide/"))) github = null;

            Scaler scaler = new Scaler();
            scaler.scale.setValue((double) Minecraft.getInstance().getWindow().getGuiScale());
            scaler.child.setValue(new WidgetUpdateLog(latest.name(), manifest.changelog(), relaunch, modrinth == null ? null : modrinth.toString(), github == null ? null : github.toString()));
            GuiDisplayer.INSTANCE.displayGui(new GuiScreenAdapter(scaler));
        } catch (Exception e) {
            FeatureCollectDiagnostics.queueSendLogAsync(e);
            logger.error("Error while checking for updates: ", e);
        }
    }
}
