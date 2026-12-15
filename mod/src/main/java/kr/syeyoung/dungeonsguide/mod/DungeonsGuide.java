/*
 *     Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 *     Copyright (C) 2021  cyoung06
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as published
 *     by the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.mod;

import kr.syeyoung.dungeonsguide.mod.online.update.VersionInfo;
import kr.syeyoung.dungeonsguide.mod.events.FabricEventBridge;
import kr.syeyoung.dungeonsguide.mod.online.privacy.WidgetPrivacyPage;
import kr.syeyoung.dungeonsguide.mod.fakeserver.DungeonRoomChunkGenerator;
import kr.syeyoung.dungeonsguide.mod.render.world.renderer.BlockHighlightFeatureRenderer;
import kr.syeyoung.dungeonsguide.mod.render.world.EntityHighlightLayer;
import kr.syeyoung.dungeonsguide.mod.render.world.renderer.BlockGhostFeatureRenderer;
import kr.syeyoung.dungeonsguide.mod.render.world.renderer.WorldImageFeatureRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.FeatureRendererRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import kr.syeyoung.dungeonsguide.mod.online.auth.AuthManager;
import kr.syeyoung.dungeonsguide.mod.gui.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.chat.ChatProcessor;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.commands.CommandDgDebug;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.CommandNode;
import kr.syeyoung.dungeonsguide.mod.commands.CommandRegistrationHelper;
import kr.syeyoung.dungeonsguide.mod.events.impl.RegisterCommandEvent;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import kr.syeyoung.dungeonsguide.mod.commands.CommandDungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.commands.CommandReparty;
import kr.syeyoung.dungeonsguide.mod.commands.CommandDgDebugRoomProcess;
import kr.syeyoung.dungeonsguide.mod.config.Config;
import kr.syeyoung.dungeonsguide.mod.config.guiconfig.configv3.ConfigGuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.config.onboarding.OnboardingWelcomePage;
import kr.syeyoung.dungeonsguide.mod.cosmetics.CosmeticsManager;
import kr.syeyoung.dungeonsguide.mod.discord.DiscordIntegrationManager;
import kr.syeyoung.dungeonsguide.mod.dungeon.DungeonFacade;
import kr.syeyoung.dungeonsguide.mod.events.EventBus;
import kr.syeyoung.dungeonsguide.mod.events.annotations.AnnotatedListenerHelper;
import kr.syeyoung.dungeonsguide.mod.events.listenerlist.BasicEventBus;
import kr.syeyoung.dungeonsguide.mod.events.listener.DungeonListener;
import kr.syeyoung.dungeonsguide.mod.events.listener.PacketListener;
import kr.syeyoung.dungeonsguide.mod.features.AbstractFeature;
import kr.syeyoung.dungeonsguide.mod.fakeserver.DungeonServerLaunchUtils;
import kr.syeyoung.dungeonsguide.mod.events.impl.AccountChangedEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.Notification;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.WidgetNotificationAutoClose;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.PassthroughManager;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Scaler;
import kr.syeyoung.dungeonsguide.mod.gui.xml.DomElementRegistry;
import kr.syeyoung.dungeonsguide.mod.overlay.OverlayManager;
import kr.syeyoung.dungeonsguide.mod.party.PartyManager;
import kr.syeyoung.dungeonsguide.mod.online.player.PlayerManager;
import kr.syeyoung.dungeonsguide.mod.online.realtime.RealtimeManager;
import kr.syeyoung.dungeonsguide.mod.utils.BlockCache;
import kr.syeyoung.dungeonsguide.mod.utils.TimeScoreUtil;
import kr.syeyoung.dungeonsguide.mod.utils.cursor.GLCursors;
import kr.syeyoung.dungeonsguide.mod.online.staticresource.StaticResourceCache;
import lombok.Getter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import kr.syeyoung.dungeonsguide.mod.utils.ProgressManager;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class DungeonsGuide implements ClientModInitializer {

    @Getter
    private static boolean firstTimeUsingDG = false;
    Logger logger = LogManager.getLogger("DungeonsGuide");

    public boolean verbose = false;
    private SkyblockStatus skyblockStatus;

    @Getter
    private final File configDir = FabricLoader.getInstance().getConfigDir().resolve("dungeonsguide").toFile();
    @Getter
    private File tempDir = new File(configDir, "tmp");

    @Getter
    public static final ThreadGroup THREAD_GROUP = new ThreadGroup("Dungeons Guide");

    public static final DefaultThreadFactory THREAD_FACTORY = new DefaultThreadFactory();

    static class DefaultThreadFactory implements ThreadFactory {
        private static final AtomicInteger poolNumber = new AtomicInteger(1);
        private final ThreadGroup group;
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        DefaultThreadFactory() {
            group = THREAD_GROUP;
            namePrefix = "pool-" +
                    poolNumber.getAndIncrement() +
                    "-thread-";
        }

        public Thread newThread(Runnable r) {
            Thread t = new Thread(group, r,
                    namePrefix + threadNumber.getAndIncrement(),
                    0);
            if (!t.isDaemon())
                t.setDaemon(true);
            if (t.getPriority() != Thread.NORM_PRIORITY)
                t.setPriority(Thread.NORM_PRIORITY);
            return t;
        }
    }

    @Getter
    private CosmeticsManager cosmeticsManager;
    @Getter
    private DungeonFacade dungeonFacade;

    @Getter
    private BlockCache blockCache;

    @Getter
    private final EventBus eventBus = new BasicEventBus();

    public DungeonsGuide(){
        instance = this;
        configDir.mkdirs();
    }

    @Override
    public void onInitializeClient() {
        FabricEventBridge.register();
        preInit();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> init(configDir));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            RealtimeManager.getInstance().cleanup();
            Config.cleanup();
        });
    }
    private static DungeonsGuide instance;

    public static DungeonsGuide getDungeonsGuide() {
        return instance;
    }

    @Getter
    CommandReparty commandReparty;
    @Getter
    CommandDungeonsGuide commandDungeonsGuide;
    CommandDgDebug commandDgDebug;
    CommandDgDebugRoomProcess commandDgDebugRoomProcess;

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandEvent event) {
        CommandRegistrationHelper.registerCommands(event.dispatcher, commandDungeonsGuide);
        CommandRegistrationHelper.registerCommands(event.dispatcher, commandDgDebug);
        CommandRegistrationHelper.registerCommands(event.dispatcher, commandDgDebugRoomProcess);

        CommandNode<FabricClientCommandSource> dg = event.dispatcher.getRoot().getChild("dg");
        for (String alias : CommandDungeonsGuide.ALIASES) {
            event.dispatcher.register(ClientCommands.literal(alias)
                    .executes(ctx -> {
                        commandDungeonsGuide.openConfig();
                        return Command.SINGLE_SUCCESS;
                    })
                    .redirect(dg));
        }
    }


    public void registerEventsForge(Object object) {
        AnnotatedListenerHelper.registerListeners(eventBus, object);
    }

    public ExecutorService registerExecutorService(ExecutorService executorService) {
        return executorService;
    }

    public ScheduledExecutorService registerExecutorService(ScheduledExecutorService executorService) {
        return executorService;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void preInit() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath("dungeonsguide", "dungeon_room"), DungeonRoomChunkGenerator.CODEC);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> helper.register(new EntityHighlightLayer(renderer)));
        FeatureRendererRegistry.register(BlockHighlightFeatureRenderer.TYPE, BlockHighlightFeatureRenderer::new);
        FeatureRendererRegistry.register(WorldImageFeatureRenderer.TYPE, WorldImageFeatureRenderer::new);
        FeatureRendererRegistry.register(BlockGhostFeatureRenderer.TYPE, BlockGhostFeatureRenderer::new);
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Identifier.fromNamespaceAndPath("dungeonsguide", "resources"), (ResourceManagerReloadListener) this::onResourceReload);
    }

    public void init(File f) {
        ProgressManager.ProgressBar progressbar = ProgressManager.push("DungeonsGuide", 5);

        GLCursors.setupCursors();


        progressbar.step("Creating Configuration");

        tempDir.mkdirs();

        File configFile = new File(configDir, "config.json");
        if (!configFile.exists()) {
            configDir.mkdirs();
            firstTimeUsingDG = true;
        }

        Config.f = configFile;

        DungeonServerLaunchUtils.deleteWorld();

        registerEventsForge(this);

        AuthManager.getInstance().init();
        registerEventsForge(AuthManager.getInstance());

        progressbar.step("Loading Native Libraries");

        try {
            NativeLoader.extractLibraryAndLoad("waterboard");
            NativeLoader.extractLibraryAndLoad("dptsp");
        } catch (IOException | UnsatisfiedLinkError | RuntimeException e) {
            e.printStackTrace();
        }

        progressbar.step("Registering Events & Commands");

        skyblockStatus = new SkyblockStatus();

        registerEventsForge(skyblockStatus);
        registerEventsForge(ChatTransmitter.INSTANCE);
        registerEventsForge(new BlockCache());
        registerEventsForge(PassthroughManager.INSTANCE);
        registerEventsForge(GuiDisplayer.INSTANCE); // was registered by the 1.8.9 loader

        FeatureRegistry.getFeatureList();




        this.blockCache = new BlockCache();

        registerEventsForge(new DungeonListener());
        this.dungeonFacade = new DungeonFacade();

        dungeonFacade.init();


        commandDungeonsGuide = new CommandDungeonsGuide();
        commandDgDebug = new CommandDgDebug();
        commandDgDebugRoomProcess = new CommandDgDebugRoomProcess();

        registerEventsForge(commandDgDebug);
        registerEventsForge(commandDungeonsGuide);

        registerEventsForge(commandReparty = new CommandReparty());

        registerEventsForge(new PacketListener());
        registerEventsForge(new Keybinds());

        registerEventsForge(PartyManager.INSTANCE);
        registerEventsForge(ChatProcessor.INSTANCE);
        registerEventsForge(PlayerManager.INSTANCE);
        StaticResourceCache.INSTANCE.getResource(StaticResourceCache.BONUS_SCORE);
        StaticResourceCache.INSTANCE.getResource(StaticResourceCache.TRIVIA_ANSWERS);
        registerEventsForge(OverlayManager.getEventHandler());


        progressbar.step("Opening connection");
        registerEventsForge(RealtimeManager.getInstance());
        RealtimeManager.getInstance().init();
        registerEventsForge(cosmeticsManager = new CosmeticsManager());


        progressbar.step("Loading Config");
        try {
            Config.loadConfig(null);
        } catch (IOException e) {
            e.printStackTrace();
        }

        DiscordIntegrationManager.INSTANCE.isLoaded();

        for (AbstractFeature abstractFeature : FeatureRegistry.getFeatureList()) {
            abstractFeature.init();
        }


        TimeScoreUtil.init();

        ProgressManager.pop(progressbar);

        VersionInfo.checkAndOpen();

        if (firstTimeUsingDG) {
            OnboardingWelcomePage onboarding = new OnboardingWelcomePage();
            Scaler scaler = new Scaler();
            scaler.child.setValue(onboarding);
            scaler.scale.exportTo(onboarding.scale);
            GuiDisplayer.INSTANCE.displayGui(new GuiScreenAdapter(scaler, null, false));
        } else {
            ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
                if (!(screen instanceof TitleScreen)) return;
                if (FeatureRegistry.PRIVACY_ONLINE.<Boolean>getParameter("prompted").getValue() && FeatureRegistry.COLLECT_ERRORS.<Boolean>getParameter("prompted").getValue() && FeatureRegistry.COLLECT_DUNGEON_ROOMS.<Boolean>getParameter("prompted").getValue()) return;
                client.execute(() -> client.gui.setScreen(new GuiScreenAdapter(new GlobalHUDScale(new WidgetPrivacyPage()), screen, true, true)));
            });
        }
    }

    // hotswap fails in dev env due to intellij auto log collection or smth. it holds ref to stacktrace.


    public void onResourceReload(ResourceManager a) {
        DomElementRegistry.onResourceManagerReload();
    }


    public SkyblockStatus getSkyblockStatus() {
        return skyblockStatus;
    }


    @SubscribeEvent
    public void onAccountChange(AccountChangedEvent changedEvent) {
        UUID uid = UUID.randomUUID();
        FeatureRegistry.NOTIFICATIONS.getRootWidget().updateNotification(uid, new WidgetNotificationAutoClose(uid, Notification.builder()
                .title("User Changed!")
                .description("Reloading Dungeons Guide for new player...")
                .titleColor(0xFFFFFF00)
                .build(), 10000));
    }


    public Class<? extends Screen> getModConfigGUI() {
        return ConfigGuiScreenAdapter.class;
    }
}
