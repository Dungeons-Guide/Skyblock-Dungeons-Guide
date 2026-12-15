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

package kr.syeyoung.dungeonsguide.loader.auth;

import com.google.common.base.Throwables;
import kr.syeyoung.dungeonsguide.loader.auth.source.AuthSourceProvider;
import kr.syeyoung.dungeonsguide.loader.auth.source.IAuthSource;
import kr.syeyoung.dungeonsguide.loader.auth.token.*;
import kr.syeyoung.dungeonsguide.loader.exceptions.auth.AuthFailedException;
import kr.syeyoung.dungeonsguide.loader.exceptions.auth.AuthenticationUnavailableException;
import lombok.Getter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.SocketTimeoutException;

public class AuthManager {
    Logger logger = LogManager.getLogger("AuthManger");

    private static AuthManager INSTANCE;

    public static AuthManager getInstance() {
        if(INSTANCE == null) INSTANCE = new AuthManager();
        return INSTANCE;
    }

    private final AuthSourceProvider authSourceProvider = new AuthSourceProvider();
    private volatile AuthToken currentToken = new NullToken();
    @Getter
    private boolean initialized;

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
        throw new IllegalStateException("weird token: "+token);
    }

    public void init() {
        if (initialized) return;
        initialized = true;

        try {
            IAuthSource source = authSourceProvider.provide();
            logger.info("Authenticating {} from {}", source.username(), source.sourceName());
            for (int attempt = 1; ; attempt++) {
                try {
                    DgAuthUtil.Challenge challenge = DgAuthUtil.requestAuth(source.profileId(), source.username());
                    DgAuthUtil.Session session = DgAuthUtil.checkSessionAuthenticityAndReturnEncapsulation(challenge, source.authenticationService(), source.profileId(), source.accessToken());
                    currentToken = DgAuthUtil.verifyAuth(challenge, session);
                    break;
                } catch (SocketTimeoutException e) {
                    if (attempt == 2) throw e;
                    logger.warn("Auth timed out, trying once more");
                }
            }
        } catch (Exception e) {
            currentToken = new FailedAuthToken(e);
            logger.error("Auth failed with message {}", String.valueOf(Throwables.getRootCause(e)), e);
        }
    }
}
