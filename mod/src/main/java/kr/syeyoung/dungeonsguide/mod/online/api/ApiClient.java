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

package kr.syeyoung.dungeonsguide.mod.online.api;

import io.sentry.BaggageHeader;
import io.sentry.Sentry;
import io.sentry.SentryTraceHeader;
import io.sentry.W3CTraceparentHeader;
import kr.syeyoung.dungeonsguide.mod.online.privacy.ConsentManager;
import kr.syeyoung.dungeonsguide.mod.online.update.VersionInfo;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class ApiClient {
    public static final String DOMAIN = "https://api.dungeons.guide";

    public record Response(int code, String body) {}

    private ApiClient() {}

    public static HttpURLConnection open(String path, String token) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(DOMAIN + path).toURL().openConnection();
        connection.setRequestProperty("User-Agent", "DungeonsGuide/" + VersionInfo.VERSION);
        if (token != null) connection.setRequestProperty("Authorization", "Bearer " + token);
        String consent = ConsentManager.getInstance().header();
        if (consent != null) connection.setRequestProperty("X-DG-Consent", consent);
        if (Sentry.isEnabled()) {
            SentryTraceHeader trace = Sentry.getTraceparent();
            W3CTraceparentHeader traceparent = trace == null ? null : new W3CTraceparentHeader(trace.getTraceId(), trace.getSpanId(), trace.isSampled());
            if (traceparent != null) connection.setRequestProperty(traceparent.getName(), traceparent.getValue());
            BaggageHeader baggage = Sentry.getBaggage();
            if (baggage != null) connection.setRequestProperty(baggage.getName(), baggage.getValue());
        }
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(15000);
        return connection;
    }

    public static Response read(HttpURLConnection connection) throws IOException {
        int code = connection.getResponseCode();
        InputStream toRead = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
        return new Response(code, toRead == null ? "" : new String(toRead.readAllBytes(), StandardCharsets.UTF_8));
    }

    public static String get(String path, String token) throws IOException {
        HttpURLConnection connection = open(path, token);
        Response response = read(connection);
        if (response.code() >= 400) throw new IOException("HTTP " + response.code() + " from " + connection.getURL() + ": " + response.body());
        return response.body();
    }

    public static Response post(String path, JSONObject body, String token) throws IOException {
        HttpURLConnection connection = open(path, token);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        return read(connection);
    }

    public static String encode(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
