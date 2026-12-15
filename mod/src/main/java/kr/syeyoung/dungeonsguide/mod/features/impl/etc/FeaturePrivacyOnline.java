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

import kr.syeyoung.dungeonsguide.mod.online.privacy.ConsentManager;
import kr.syeyoung.dungeonsguide.mod.config.types.TCBoolean;
import kr.syeyoung.dungeonsguide.mod.features.FeatureParameter;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;

public class FeaturePrivacyOnline extends SimpleFeature {
    public FeaturePrivacyOnline() {
        super("Privacy", "Online features", "Show that you use Dungeons Guide, join Dungeons Guide parties, and show your cosmetics to others", "privacy.online", true);
        addParameter("prompted", new FeatureParameter<Boolean>("prompted", "Was this prompted?", "Did the first launch privacy screen show this yet?", false, TCBoolean.INSTANCE));
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        ConsentManager.getInstance().set(ConsentManager.ONLINE, enabled ? ConsentManager.ONLINE_VERSION : 0);
    }
}
