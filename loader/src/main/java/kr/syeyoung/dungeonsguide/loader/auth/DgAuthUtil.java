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

import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import kr.syeyoung.dungeonsguide.loader.ApiClient;
import kr.syeyoung.dungeonsguide.loader.auth.token.DGAuthToken;
import kr.syeyoung.dungeonsguide.loader.exceptions.http.AuthServerException;
import kr.syeyoung.dungeonsguide.loader.exceptions.http.ResponseParsingException;
import org.json.JSONException;
import org.json.JSONObject;

import javax.crypto.Cipher;
import javax.crypto.KDF;
import javax.crypto.KEM;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.HKDFParameterSpec;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

public class DgAuthUtil {
    private DgAuthUtil(){}

    private static JSONObject post(String path, JSONObject body) throws IOException {
        ApiClient.Response response = ApiClient.post(path, body, null);
        JSONObject json;
        try {
            json = new JSONObject(response.body());
        } catch (JSONException e) {
            throw new ResponseParsingException(response.body(), e);
        }
        if (response.code() >= 400) throw new AuthServerException(response.code(), json.optString("error"), response.body());
        return json;
    }

    public record Challenge(String challenge, String serverId, PublicKey publicKey) {}

    public record Session(byte[] secret, byte[] encapsulation) {}

    public static Challenge requestAuth(UUID profileId, String username) throws IOException, GeneralSecurityException {
        JSONObject challenge = post("/v3/auth/challenge", new JSONObject().put("uuid", profileId.toString()).put("name", username));
        PublicKey publicKey = KeyFactory.getInstance("ML-KEM").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(challenge.getString("publicKey"))));
        return new Challenge(challenge.getString("challenge"), challenge.getString("serverId"), publicKey);
    }

    public static Session checkSessionAuthenticityAndReturnEncapsulation(Challenge challenge, YggdrasilAuthenticationService authenticationService, UUID profileId, String accessToken) throws GeneralSecurityException, AuthenticationException {
        KEM.Encapsulated encapsulated = KEM.getInstance("ML-KEM").newEncapsulator(challenge.publicKey()).encapsulate();
        byte[] secret = encapsulated.key().getEncoded();

        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        digest.update(challenge.serverId().getBytes(StandardCharsets.ISO_8859_1));
        digest.update(secret);
        digest.update(challenge.publicKey().getEncoded());

        authenticationService.createMinecraftSessionService().joinServer(profileId, accessToken, new BigInteger(digest.digest()).toString(16));
        return new Session(secret, encapsulated.encapsulation());
    }

    public static DGAuthToken verifyAuth(Challenge challenge, Session session) throws IOException, GeneralSecurityException {
        JSONObject response = post("/v3/auth/login", new JSONObject().put("challenge", challenge.challenge()).put("encapsulation", Base64.getEncoder().encodeToString(session.encapsulation())));
        byte[] challengeBytes = challenge.challenge().getBytes(StandardCharsets.UTF_8);
        SecretKey key = KDF.getInstance("HKDF-SHA256").deriveKey("AES", HKDFParameterSpec.ofExtract().addIKM(session.secret()).addSalt(challengeBytes)
                .thenExpand("dg-v3-login-response".getBytes(StandardCharsets.UTF_8), 32));
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, Base64.getDecoder().decode(response.getString("nonce"))));
        cipher.updateAAD(challengeBytes);
        JSONObject token = new JSONObject(new String(cipher.doFinal(Base64.getDecoder().decode(response.getString("ciphertext"))), StandardCharsets.UTF_8));
        return new DGAuthToken(token.getString("token"), Instant.parse(token.getString("expiresAt")));
    }
}
