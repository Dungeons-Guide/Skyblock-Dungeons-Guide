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

package kr.syeyoung.dungeonsguide.loader.branch;

import kr.syeyoung.dungeonsguide.loader.ApiClient;
import kr.syeyoung.dungeonsguide.loader.LoaderConfig;
import kr.syeyoung.dungeonsguide.loader.LoaderMeta;
import kr.syeyoung.dungeonsguide.loader.auth.AuthManager;
import kr.syeyoung.dungeonsguide.loader.exceptions.NoVersionFoundException;
import kr.syeyoung.dungeonsguide.loader.exceptions.http.ResponseParsingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class UpdateRetrieverUtil {
    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");
    private static final Duration DEFAULT_MARGIN = Duration.ofDays(3);

    public static List<UpdateBranch> getUpdateBranches() throws IOException {
        String payload = ApiClient.get("/v3/updates/branches", AuthManager.getInstance().getWorkingTokenOrNull());
        try {
            JSONArray jsonArray = new JSONArray(payload);
            List<UpdateBranch> branches = new ArrayList<>();
            for (int i = 0; i < jsonArray.length(); i++)
                branches.add(UpdateBranch.of(jsonArray.getJSONObject(i)));
            return branches;
        } catch (JSONException e) {
            throw new ResponseParsingException(payload, e);
        }
    }

    public static List<Update> getVersions(String branch, int limit, Instant before) throws IOException {
        String payload = ApiClient.get("/v3/updates/branches/" + ApiClient.encode(branch) + "/versions?limit=" + limit + (before == null ? "" : "&before=" + ApiClient.encode(before.toString())), AuthManager.getInstance().getWorkingTokenOrNull());
        try {
            JSONArray jsonArray = new JSONArray(payload);
            List<Update> updates = new ArrayList<>();
            for (int i = 0; i < jsonArray.length(); i++)
                updates.add(Update.of(jsonArray.getJSONObject(i)));
            return updates;
        } catch (JSONException | DateTimeParseException e) {
            throw new ResponseParsingException(payload, e);
        }
    }

    public static Update getUpdate(String branch, String name) throws IOException {
        String payload = ApiClient.get("/v3/updates/branches/" + ApiClient.encode(branch) + "/versions/" + ApiClient.encode(name), AuthManager.getInstance().getWorkingTokenOrNull());
        try {
            return Update.of(new JSONObject(payload));
        } catch (JSONException | DateTimeParseException e) {
            throw new ResponseParsingException(payload, e);
        }
    }

    public static InputStream downloadFile(String branch, String version, String assetName) throws IOException {
        HttpURLConnection connection = ApiClient.open("/v3/updates/branches/" + ApiClient.encode(branch) + "/versions/" + ApiClient.encode(version) + "/assets/" + ApiClient.encode(assetName), AuthManager.getInstance().getWorkingTokenOrNull());
        connection.setInstanceFollowRedirects(false);
        if (connection.getResponseCode() != HttpURLConnection.HTTP_MOVED_TEMP) {
            ApiClient.Response response = ApiClient.read(connection);
            throw new IOException("HTTP " + response.code() + " from " + connection.getURL() + ": " + response.body());
        }
        String location = connection.getHeaderField("Location");
        if (location == null) throw new IOException("No download location for " + branch + "/" + version + "/" + assetName);

        HttpURLConnection download = (HttpURLConnection) URI.create(location).toURL().openConnection();
        download.setRequestProperty("User-Agent", "DungeonsGuideLoader/" + LoaderMeta.LOADER_VERSION);
        download.setConnectTimeout(3000);
        download.setReadTimeout(10000);
        if (download.getResponseCode() >= 400) {
            ApiClient.Response response = ApiClient.read(download);
            throw new IOException("HTTP " + response.code() + " from " + download.getURL() + ": " + response.body());
        }
        return download.getInputStream();
    }

    public record VersionInfo(UpdateBranch branch, Update update) {}

    public static VersionInfo getIds(String branch, String version, LoaderConfig config) throws IOException, NoVersionFoundException {
        List<UpdateBranch> branches = getUpdateBranches().stream().filter(a -> "mod".equals(a.manifest().optString("kind"))).toList();
        Map<String, BranchPayload> payloads = BranchPayload.verifyAll(branches, config);

        String key = branch;
        if (branch.equals("$default")) {
            List<BranchPayload> defaults = payloads.values().stream().filter(BranchPayload::isDefault).toList();
            long cutoff = Instant.now().minus(DEFAULT_MARGIN).getEpochSecond();
            List<BranchPayload> counted = (defaults.size() == 1 ? defaults : defaults.stream().filter(a -> a.issued() <= cutoff).toList())
                    .stream().sorted(Comparator.comparingLong(BranchPayload::issued).reversed()).toList();
            if (counted.isEmpty()) throw new NoVersionFoundException(branch, version, "No default branch");
            if (counted.size() > 1 && counted.get(0).issued() == counted.get(1).issued())
                throw new NoVersionFoundException(branch, version, "More than one default branch issued at " + counted.get(0).issued());
            key = counted.get(0).branch();
        }
        String targetKey = key;
        UpdateBranch target = branches.stream().filter(a -> a.key().equals(targetKey)).findFirst()
                .orElseThrow(() -> new NoVersionFoundException(branch, version, "No such branch: " + targetKey));

        if (!version.equals("latest")) return new VersionInfo(target, getUpdate(target.key(), version));
        Instant before = null;
        while (true) {
            List<Update> updates = getVersions(target.key(), 20, before);
            if (updates.isEmpty()) throw new NoVersionFoundException(branch, version, "No " + LoaderMeta.PLATFORM + " build for Minecraft " + LoaderMeta.MINECRAFT);
            for (Update update : updates) {
                try {
                    if (VersionManifest.of(update.manifest()).findJar(LoaderMeta.PLATFORM, LoaderMeta.MINECRAFT) != null) return new VersionInfo(target, update);
                } catch (JSONException e) {
                    logger.warn("Skipping {}/{} with an unreadable manifest", target.key(), update.name(), e);
                }
            }
            before = updates.get(updates.size() - 1).releasedAt();
        }
    }
}
