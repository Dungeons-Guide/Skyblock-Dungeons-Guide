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

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record VersionManifest(int loaderVersion, String changelog, List<Jar> jars, Map<String, String> links) {
    public VersionManifest {
        jars = List.copyOf(jars);
        links = Map.copyOf(links);
    }

    public record Jar(String platform, List<String> minecraft, String jar) {
        public Jar {
            minecraft = List.copyOf(minecraft);
        }

        public static Jar of(JSONObject json) {
            List<String> minecraft = new ArrayList<>();
            JSONArray versions = json.getJSONArray("minecraft");
            for (int i = 0; i < versions.length(); i++)
                minecraft.add(versions.getString(i));
            return new Jar(json.getString("platform"), minecraft, json.getString("jar"));
        }
    }

    public static VersionManifest of(JSONObject json) {
        List<Jar> jars = new ArrayList<>();
        JSONArray array = json.getJSONArray("jars");
        for (int i = 0; i < array.length(); i++)
            jars.add(Jar.of(array.getJSONObject(i)));
        Map<String, String> links = new HashMap<>();
        JSONObject linksJson = json.optJSONObject("links");
        if (linksJson != null)
            for (String site : linksJson.keySet())
                links.put(site, linksJson.getString(site));
        return new VersionManifest(json.getInt("loaderVersion"), json.getString("changelog"), jars, links);
    }

    public Jar findJar(String platform, String minecraft) {
        Jar found = null;
        for (Jar jar : jars) {
            if (!jar.platform().equals(platform) || !jar.minecraft().contains(minecraft)) continue;
            if (found != null) throw new IllegalStateException("More than one " + platform + " jar for Minecraft " + minecraft);
            found = jar;
        }
        return found;
    }
}
