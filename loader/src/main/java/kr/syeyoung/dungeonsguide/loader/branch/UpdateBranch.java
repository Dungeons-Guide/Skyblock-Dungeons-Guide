/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2021  cyoung06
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

import org.json.JSONObject;

public record UpdateBranch(String key, String name, boolean restricted, boolean downloadRestricted, boolean canDownload, JSONObject manifest) {
    public static UpdateBranch of(JSONObject json) {
        return new UpdateBranch(
                json.getString("key"),
                json.getString("name"),
                json.optBoolean("restricted"),
                json.optBoolean("downloadRestricted"),
                json.optBoolean("canDownload"),
                json.optJSONObject("manifest") == null ? new JSONObject() : json.getJSONObject("manifest"));
    }

    public JSONObject toJson() {
        return new JSONObject()
                .put("key", key)
                .put("name", name)
                .put("restricted", restricted)
                .put("downloadRestricted", downloadRestricted)
                .put("canDownload", canDownload)
                .put("manifest", manifest);
    }
}
