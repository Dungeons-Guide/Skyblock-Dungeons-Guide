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

package kr.syeyoung.dungeonsguide.loader;

import kr.syeyoung.dungeonsguide.loader.auth.AuthManager;
import kr.syeyoung.dungeonsguide.loader.branch.BranchState;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateRetrieverUtil;
import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import kr.syeyoung.dungeonsguide.loader.exceptions.MandatoryVersionException;
import kr.syeyoung.dungeonsguide.loader.exceptions.NoSuitableLoaderFoundException;
import kr.syeyoung.dungeonsguide.loader.exceptions.NoVersionFoundException;
import kr.syeyoung.dungeonsguide.loader.gui.ChooserWindow;
import kr.syeyoung.dungeonsguide.loader.gui.ErrorWindow;
import kr.syeyoung.dungeonsguide.loader.gui.MandatoryUpdateWindow;
import kr.syeyoung.dungeonsguide.loader.gui.SplashWindow;
import kr.syeyoung.dungeonsguide.loader.source.IDGSource;
import kr.syeyoung.dungeonsguide.loader.source.JarSource;
import kr.syeyoung.dungeonsguide.loader.source.LocalSource;
import kr.syeyoung.dungeonsguide.loader.source.RemoteSource;
import io.sentry.Sentry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.fabricmc.loader.impl.FormattedException;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class FabricEntrypoint implements PreLaunchEntrypoint, ClientModInitializer {
    public static final String DOMAIN = "https://api.dungeons.guide";

    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");

    private static ChainLoader chainLoader;

    @Override
    public void onPreLaunch() {
        if (FabricLoader.getInstance().isModLoaded("dungeonsguide")) {
            logger.info("Dungeons Guide is already loaded, not chain-loading");
            return;
        }

        Path extractDir = FabricLoader.getInstance().getGameDir().resolve(".dungeonsguide");
        LoaderConfig config;
        BranchState state;
        try {
            config = LoaderConfig.load(FabricLoader.getInstance().getConfigDir().resolve("dungeonsguide").resolve("loader.toml"));
            config.save();
            state = BranchState.load(extractDir.resolve("branches.toml"));
        } catch (IOException | RuntimeException e) {
            logger.error("Failed to read loader.toml or branches.toml", e);
            return;
        }

        String sentryDsn = "";
        try (InputStream in = FabricEntrypoint.class.getResourceAsStream("/loaderMeta.properties")) {
            if (in != null) {
                Properties meta = new Properties();
                meta.load(in);
                sentryDsn = meta.getProperty("SENTRY_DSN", "");
            }
        } catch (IOException e) {
            logger.warn("Failed to read loaderMeta.properties", e);
        }
        if (config.isDiagnostics() && !sentryDsn.isEmpty()) {
            String dsn = sentryDsn;
            Sentry.init(options -> {
                options.setDsn(dsn);
                options.setRelease("dungeonsguide-loader@" + FabricLoader.getInstance().getModContainer("dungeonsguide_loader").orElseThrow().getMetadata().getVersion().getFriendlyString());
                options.setSendDefaultPii(false);
                options.setAttachServerName(false);
                options.setEnableUncaughtExceptionHandler(false);
                options.setEnableAutoSessionTracking(false);
                options.setTag("minecraft", LoaderMeta.MINECRAFT);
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

        ChainLoader loader = new ChainLoader(extractDir);
        try {
            IDGSource source = null;
            boolean choose = Boolean.getBoolean("dg.choose");
            String loaderName = System.getProperty("dg.loader", config.getModsource());
            if (!choose) {
                try {
                    if ("devenv".equals(loaderName)) {
                        throw new DungeonsGuideLoadingException("devenv: dungeonsguide is not loaded by Fabric");
                    } else if ("local".equals(loaderName) || ("auto".equals(loaderName) && FabricEntrypoint.class.getResource(LocalSource.CLASS) != null)) {
                        source = new LocalSource();
                    } else if ("jar".equals(loaderName) || ("auto".equals(loaderName) && FabricEntrypoint.class.getResource(JarSource.BUNDLED) != null)) {
                        source = new JarSource(extractDir, state);
                    } else if ("remote".equals(loaderName) || "auto".equals(loaderName)) {
                        String branch = System.getProperty("branch", config.getRemoteBranch());
                        String version = System.getProperty("version", config.getRemoteVersion());
                        SplashWindow signingIn = null;
                        try {
                            signingIn = new SplashWindow("Signing in…", null, true);
                        } catch (IOException e) {
                            logger.warn("Failed to show the splash", e);
                        }
                        UpdateRetrieverUtil.VersionInfo versionInfo;
                        boolean shift = false;
                        try {
                            AuthManager.getInstance().init();
                            try {
                                versionInfo = UpdateRetrieverUtil.getIds(branch, version, state);
                            } catch (IOException e) {
                                throw new NoVersionFoundException(branch, version, "IO err", e);
                            } catch (RuntimeException e) {
                                throw new DungeonsGuideLoadingException("remote:" + branch + "/" + version, e);
                            }
                            if (signingIn != null) {
                                try {
                                    shift = signingIn.waitForChoose(0, 10000);
                                } catch (IOException e) {
                                    logger.warn("Failed to read the splash", e);
                                }
                            }
                        } finally {
                            if (signingIn != null) signingIn.close();
                        }
                        if (shift) {
                            choose = true;
                        } else if (versionInfo.branch().canDownload()) {
                            source = new RemoteSource(versionInfo.branch(), versionInfo.update(), extractDir, state);
                        } else {
                            logger.info("No download access to {}, opening the chooser", versionInfo.branch().key());
                            choose = true;
                        }
                    } else {
                        throw new NoSuitableLoaderFoundException(System.getProperty("dg.loader"), config.getModsource());
                    }
                } catch (NoSuitableLoaderFoundException | NoVersionFoundException e) {
                    logger.error("No Dungeons Guide version to load", e);
                    choose = true;
                }
            }

            if (!choose && (config.isSplash() || source instanceof JarSource jarSource && jarSource.getWarning() != null)) {
                try (SplashWindow splash = new SplashWindow("Loading Dungeons Guide " + source.sourceName() + ":" + source.version(), source instanceof JarSource jarSource ? jarSource.getWarning() : null, config.isSplash())) {
                    choose = splash.waitForChoose(2000, 10000);
                } catch (IOException e) {
                    logger.warn("Failed to show the splash", e);
                }
            }

            if (choose && !AuthManager.getInstance().isInitialized()) {
                try (SplashWindow signingIn = new SplashWindow("Signing in…", null, true)) {
                    AuthManager.getInstance().init();
                } catch (IOException e) {
                    logger.warn("Failed to show the splash", e);
                }
                AuthManager.getInstance().init();
            }
            if (choose) {
                try (ChooserWindow chooser = new ChooserWindow()) {
                    source = chooser.choose(extractDir, config, state);
                } catch (IOException e) {
                    throw new DungeonsGuideLoadingException("The version chooser failed", e);
                }
            }
            if (source == null) return;

            loader.load(source);
            chainLoader = loader;
        } catch (FormattedException e) {
            try {
                Method handleFormattedException = FabricLauncherBase.class.getDeclaredMethod("handleFormattedException", FormattedException.class);
                handleFormattedException.setAccessible(true);
                handleFormattedException.invoke(null, e);
            } catch (ReflectiveOperationException e2) {
                e.addSuppressed(e2);
                throw e;
            }
        } catch (MandatoryVersionException e) {
            logger.error("Dungeons Guide needs a mandatory update", e);
            try (MandatoryUpdateWindow window = new MandatoryUpdateWindow()) {
                window.waitForContinue();
            } catch (IOException e2) {
                logger.error("Failed to show the mandatory update window", e2);
            }
        } catch (DungeonsGuideLoadingException e) {
            logger.error("Failed to load Dungeons Guide", e);
            Sentry.captureException(e);
            Sentry.flush(2000);
            try (ErrorWindow error = new ErrorWindow(e)) {
                error.waitForContinue();
            } catch (IOException e2) {
                logger.error("Failed to show the error window", e2);
            }
        }
    }

    @Override
    public void onInitializeClient() {
        if (chainLoader == null) return;
        try {
            chainLoader.initialize();
        } catch (DungeonsGuideLoadingException e) {
            logger.error("Failed to initialize Dungeons Guide", e);
            Sentry.captureException(e);
            Sentry.flush(2000);
            try (ErrorWindow error = new ErrorWindow(e)) {
                error.waitForContinue();
            } catch (IOException e2) {
                logger.error("Failed to show the error window", e2);
            }
        }
    }
}
