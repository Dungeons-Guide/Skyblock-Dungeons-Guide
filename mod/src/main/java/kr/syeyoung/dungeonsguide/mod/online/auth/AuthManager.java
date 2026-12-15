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

package kr.syeyoung.dungeonsguide.mod.online.auth;

import com.google.common.base.Throwables;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import kr.syeyoung.dungeonsguide.mod.online.auth.source.AuthSourceProvider;
import kr.syeyoung.dungeonsguide.mod.online.auth.source.IAuthSource;
import kr.syeyoung.dungeonsguide.mod.online.auth.token.AuthToken;
import kr.syeyoung.dungeonsguide.mod.online.auth.token.DGAuthToken;
import kr.syeyoung.dungeonsguide.mod.online.auth.token.FailedAuthToken;
import kr.syeyoung.dungeonsguide.mod.online.auth.token.NullToken;
import kr.syeyoung.dungeonsguide.mod.events.impl.AuthChangedEvent;
import kr.syeyoung.dungeonsguide.mod.online.auth.exceptions.AuthFailedException;
import kr.syeyoung.dungeonsguide.mod.online.auth.exceptions.AuthenticationUnavailableException;
import kr.syeyoung.dungeonsguide.mod.events.FabricEventBridge;
import kr.syeyoung.dungeonsguide.mod.gui.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.gui.WidgetError;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.AccountChangedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ClientTickEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.Notification;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.WidgetNotification;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class AuthManager {
    private static final Logger logger = LogManager.getLogger("AuthManager");

    private static final long INITIAL_RETRY_DELAY = 2000;
    private static final long MAX_RETRY_DELAY = 5 * 60 * 1000;
    private static final Duration REFRESH_MARGIN = Duration.ofMinutes(5);

    private static AuthManager INSTANCE;
    public static AuthManager getInstance() {
        if (INSTANCE == null) INSTANCE = new AuthManager();
        return INSTANCE;
    }

    private final AuthSourceProvider authSourceProvider = new AuthSourceProvider();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(new ThreadFactoryBuilder().setNameFormat("DgAuth Pool").setDaemon(true).build());
    private volatile AuthToken currentToken = new NullToken();
    private ScheduledFuture<?> scheduledReAuth;
    private long retryDelay = INITIAL_RETRY_DELAY;

    private User lastUser;

    private static final UUID authenticationFailure = UUID.randomUUID();
    private volatile boolean shouldAuthNotif = true;

    public AuthToken getToken() {
        return currentToken;
    }

    public String getWorkingTokenOrNull() {
        AuthToken token = currentToken;
        if (token instanceof DGAuthToken) return token.getToken();
        return null;
    }

    public String getWorkingTokenOrThrow() {
        AuthToken token = currentToken;
        if (token instanceof DGAuthToken) return token.getToken();
        if (token instanceof FailedAuthToken failed) throw new AuthFailedException(failed.getException());
        if (token instanceof NullToken) throw new AuthenticationUnavailableException("Null Token");
        throw new IllegalStateException("weird token: " + token);
    }

    public void init() {
        if (lastUser != null) throw new IllegalStateException("Can not init AuthManager twice");
        lastUser = Minecraft.getInstance().getUser();
        scheduler.execute(this::reAuth);
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (event.phase != ClientTickEvent.Phase.END) return;
        User user = Minecraft.getInstance().getUser();
        if (user.getProfileId().equals(lastUser.getProfileId())) return;

        User previous = lastUser;
        lastUser = user;
        FabricEventBridge.fire(new AccountChangedEvent(previous, user));
        scheduler.execute(this::reAuth);
    }

    private void reAuth() {
        cancelScheduledReAuth();
        try {
            IAuthSource source = authSourceProvider.provide();
            DgAuthUtil.Challenge challenge = DgAuthUtil.requestAuth(source.profileId(), source.username());
            DgAuthUtil.Session session = DgAuthUtil.checkSessionAuthenticityAndReturnEncapsulation(challenge, source.sessionService(), source.profileId(), source.accessToken());
            onNewToken(DgAuthUtil.verifyAuth(challenge, session));
        } catch (Exception e) {
            onAuthFailure("Re-auth", e);
        }
    }

    private void onNewToken(AuthToken token) {
        currentToken = token;
        retryDelay = INITIAL_RETRY_DELAY;
        scheduleReAuth(Duration.between(Instant.now(), token.getExpiryInstant().minus(REFRESH_MARGIN)).toMillis());

        Minecraft.getInstance().execute(() -> {
            FeatureRegistry.NOTIFICATIONS.getRootWidget().removeNotification(authenticationFailure);
            FabricEventBridge.fire(new AuthChangedEvent(token));
        });
    }

    private void onAuthFailure(String action, Exception e) {
        currentToken = new FailedAuthToken(e);
        if (shouldAuthNotif) {
            Minecraft.getInstance().execute(() -> FeatureRegistry.NOTIFICATIONS.getRootWidget().updateNotification(authenticationFailure, new WidgetNotification(authenticationFailure, Notification.builder()
                    .title("Auth Error")
                    .description("Authentication Error Occurred\n" + e.getMessage())
                    .titleColor(0xFFFF0000)
                    .onClick(() -> {
                        shouldAuthNotif = false;
                        FeatureRegistry.NOTIFICATIONS.getRootWidget().removeNotification(authenticationFailure);
                        GuiDisplayer.INSTANCE.displayGui(new GuiScreenAdapter(new GlobalHUDScale(new WidgetError(e))));
                    })
                    .build())));
        }
        logger.error("{} failed with message {}, trying again in {} ms", action, String.valueOf(Throwables.getRootCause(e)), retryDelay);
        scheduleReAuth(retryDelay);
        retryDelay = Math.min(retryDelay * 2, MAX_RETRY_DELAY);
    }

    private void scheduleReAuth(long delayMillis) {
        scheduledReAuth = scheduler.schedule(this::reAuth, Math.max(0, delayMillis), TimeUnit.MILLISECONDS);
    }

    private void cancelScheduledReAuth() {
        if (scheduledReAuth != null) scheduledReAuth.cancel(false);
        scheduledReAuth = null;
    }
}
