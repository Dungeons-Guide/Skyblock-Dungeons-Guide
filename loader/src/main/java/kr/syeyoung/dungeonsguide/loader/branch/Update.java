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

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record Update(String name, JSONObject manifest, Instant releasedAt, List<Asset> assets) {
    public Update {
        assets = List.copyOf(assets);
    }

    public record Asset(String name, long size, String sha256, Signature signature) {
        public static Asset of(JSONObject json) {
            return new Asset(json.getString("name"), json.getLong("size"), json.getString("sha256"), json.isNull("signature") ? null : Signature.of(json.getJSONObject("signature")));
        }

        public JSONObject toJson() {
            return new JSONObject()
                    .put("name", name)
                    .put("size", size)
                    .put("sha256", sha256)
                    .put("signature", signature == null ? JSONObject.NULL : signature.toJson());
        }
    }

    public record Signature(String policy, String signature, String certificateChain) {
        public static Signature of(JSONObject json) {
            return new Signature(json.getString("policy"), json.getString("signature"), json.getString("certificateChain"));
        }

        public JSONObject toJson() {
            return new JSONObject()
                    .put("policy", policy)
                    .put("signature", signature)
                    .put("certificateChain", certificateChain);
        }
    }

    public static Update of(JSONObject json) {
        List<Asset> assets = new ArrayList<>();
        JSONArray array = json.getJSONArray("assets");
        for (int i = 0; i < array.length(); i++)
            assets.add(Asset.of(array.getJSONObject(i)));
        return new Update(
                json.getString("name"),
                json.optJSONObject("manifest") == null ? new JSONObject() : json.getJSONObject("manifest"),
                Instant.parse(json.getString("releasedAt")),
                assets);
    }

    public JSONObject toJson() {
        JSONArray array = new JSONArray();
        for (Asset asset : assets)
            array.put(asset.toJson());
        return new JSONObject()
                .put("name", name)
                .put("manifest", manifest)
                .put("releasedAt", releasedAt.toString())
                .put("assets", array);
    }
}
