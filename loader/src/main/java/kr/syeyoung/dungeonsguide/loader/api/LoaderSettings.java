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

package kr.syeyoung.dungeonsguide.loader.api;

import kr.syeyoung.dungeonsguide.loader.LoaderConfig;

/** The loader's settings, for the mod while it runs. Null when the loader did not load Dungeons Guide. */
public interface LoaderSettings {
    static LoaderSettings getInstance() {
        return LoaderConfig.getInstance();
    }

    boolean isSplash();

    void setSplash(boolean splash);

    boolean isDiagnostics();

    void setDiagnostics(boolean diagnostics);

    void save();
}
