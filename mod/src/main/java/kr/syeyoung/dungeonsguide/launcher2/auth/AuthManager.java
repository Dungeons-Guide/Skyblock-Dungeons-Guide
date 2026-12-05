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

package kr.syeyoung.dungeonsguide.launcher2.auth;

import com.google.common.base.Throwables;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import kr.syeyoung.dungeonsguide.launcher2.FabricEventBridge;
import kr.syeyoung.dungeonsguide.launcher2.auth.token.*;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.AccountChangedEvent;
import kr.syeyoung.dungeonsguide.launcher2.events.AuthChangedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ClientTickEvent;
import kr.syeyoung.dungeonsguide.launcher2.exceptions.auth.AuthFailedException;
import kr.syeyoung.dungeonsguide.launcher2.exceptions.auth.AuthenticationUnavailableException;
import kr.syeyoung.dungeonsguide.launcher2.exceptions.auth.PrivacyPolicyRequiredException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;


public class AuthManager {
    Logger logger = LogManager.getLogger("AuthManger");

    private static final long INITIAL_RETRY_DELAY = 2000;
    private static final long MAX_RETRY_DELAY = 5 * 60 * 1000;
    private static final Duration REFRESH_MARGIN = Duration.ofMinutes(5);

    private static AuthManager INSTANCE;
    public static AuthManager getInstance() {
        if(INSTANCE == null) INSTANCE = new AuthManager();
        return INSTANCE;
    }

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(new ThreadFactoryBuilder().setNameFormat("DgAuth Pool").build());
    private volatile AuthToken currentToken = new NullToken();
    private ScheduledFuture<?> scheduledReAuth;
    private long retryDelay = INITIAL_RETRY_DELAY;

    private User lastUser;

    public AuthToken getToken() {
        return currentToken;
    }
    public String getWorkingTokenOrNull() {
        AuthToken token = currentToken;
        if (token instanceof DGAuthToken) return token.getToken();
        else return null;
    }

    /**
     * @throws AuthenticationUnavailableException variations of it.
     * @return actual dg token
     */
    public String getWorkingTokenOrThrow() {
        AuthToken token = currentToken;
        if (token instanceof DGAuthToken) return token.getToken();
        else if (token instanceof FailedAuthToken) throw new AuthFailedException(((FailedAuthToken) token).getException());
        else if (token instanceof NullToken) throw new AuthenticationUnavailableException("Null Token");
        else if (token instanceof PrivacyPolicyRequiredToken) throw new PrivacyPolicyRequiredException();
        throw new IllegalStateException("weird token: "+token);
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

    public void acceptPrivacyPolicy(long version) {
        scheduler.execute(() -> {
            AuthToken token = currentToken;
            if (!(token instanceof PrivacyPolicyRequiredToken)) return;
            cancelScheduledReAuth();
            try {
                onNewToken(DgAuthUtil.acceptNewPrivacyPolicy(token.getToken(), version));
            } catch (Exception e) {
                onAuthFailure("Accepting the Privacy Policy", e);
            }
        });
    }

    private void reAuth() {
        cancelScheduledReAuth();
        try {
            String token = DgAuthUtil.requestAuth();
            byte[] encSecret = DgAuthUtil.checkSessionAuthenticityAndReturnEncryptedSecret(token);
            onNewToken(DgAuthUtil.verifyAuth(token, encSecret));
        } catch (Exception e) {
            onAuthFailure("Re-auth", e);
        }
    }

    private void onNewToken(AuthToken token) {
        currentToken = token;
        retryDelay = INITIAL_RETRY_DELAY;
        if (token instanceof PrivacyPolicyRequiredToken)
            logger.warn("Privacy Policy acceptance required");
        if (token instanceof DGAuthToken)
            scheduleReAuth(Duration.between(Instant.now(), token.getExpiryInstant().minus(REFRESH_MARGIN)).toMillis());

        Minecraft.getInstance().execute(() -> FabricEventBridge.fire(new AuthChangedEvent(token)));
    }

    private void onAuthFailure(String action, Exception e) {
        currentToken = new FailedAuthToken(e);
        // TODO: auth notifications are deferred until the loader auth design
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
