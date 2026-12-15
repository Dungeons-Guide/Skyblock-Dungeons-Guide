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

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;

public record LoaderInfo(String source, String branch, String version) {
    public static LoaderInfo current() {
        CustomValue value = FabricLoader.getInstance().getModContainer("dungeonsguide")
                .map(container -> container.getMetadata().getCustomValue("dungeonsguide:loader"))
                .orElse(null);
        if (value == null) return null;
        CustomValue.CvObject object = value.getAsObject();
        return new LoaderInfo(
                object.get("source").getAsString(),
                object.containsKey("branch") ? object.get("branch").getAsString() : null,
                object.get("version").getAsString());
    }
}
