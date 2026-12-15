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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc;

import com.google.gson.JsonObject;
import kr.syeyoung.dungeonsguide.loader.api.LoaderSettings;
import kr.syeyoung.dungeonsguide.mod.features.AbstractFeature;
import net.fabricmc.loader.api.FabricLoader;

public class FeatureVersionSplash extends AbstractFeature {
    public FeatureVersionSplash() {
        super("Misc", "Version Selection Splash", "Show a 2 second splash when the game starts, where holding Shift opens the Dungeons Guide version chooser", "misc.versionsplash");
        super.setEnabled(FabricLoader.getInstance().isModLoaded("dungeonsguide_loader") && LoaderSettings.getInstance() != null && LoaderSettings.getInstance().isSplash());
    }

    @Override
    public void loadConfig(JsonObject jsonObject) {
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!FabricLoader.getInstance().isModLoaded("dungeonsguide_loader") || LoaderSettings.getInstance() == null) return;
        LoaderSettings.getInstance().setSplash(enabled);
    }

    @Override
    public JsonObject saveConfig() {
        if (FabricLoader.getInstance().isModLoaded("dungeonsguide_loader") && LoaderSettings.getInstance() != null)
            LoaderSettings.getInstance().save();
        return new JsonObject();
    }
}
