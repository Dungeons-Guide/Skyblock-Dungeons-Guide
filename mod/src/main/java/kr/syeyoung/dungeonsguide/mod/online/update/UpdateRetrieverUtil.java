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

package kr.syeyoung.dungeonsguide.mod.online.update;

import kr.syeyoung.dungeonsguide.mod.online.api.ApiClient;
import kr.syeyoung.dungeonsguide.mod.online.auth.AuthManager;
import kr.syeyoung.dungeonsguide.mod.online.auth.exceptions.ResponseParsingException;
import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class UpdateRetrieverUtil {
    private UpdateRetrieverUtil() {}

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
}
