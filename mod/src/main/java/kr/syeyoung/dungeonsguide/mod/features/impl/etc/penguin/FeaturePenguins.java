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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc.penguin;

import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.cosmetics.ActiveCosmetic;
import kr.syeyoung.dungeonsguide.mod.cosmetics.CosmeticData;
import kr.syeyoung.dungeonsguide.mod.cosmetics.CosmeticsManager;
import kr.syeyoung.dungeonsguide.mod.events.annotations.DGEventHandler;
import kr.syeyoung.dungeonsguide.mod.events.impl.EntityRenderersReloadEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderPlayerEvent;
import kr.syeyoung.dungeonsguide.mod.features.SimpleFeature;
import net.minecraft.world.entity.player.Player;

import java.util.List;


public class FeaturePenguins extends SimpleFeature {
    private PenguinRenderer renderer;

    public FeaturePenguins() {
        super("Player & Mob", "Penguins", "Awwww", "etc.penguin", false);
    }

    @DGEventHandler(ignoreDisabled = true, triggerOutOfSkyblock = true)
    public void onEntityRenderersReload(EntityRenderersReloadEvent event) {
        renderer = new PenguinRenderer(event.context);
    }

    @DGEventHandler(ignoreDisabled = true, triggerOutOfSkyblock = true)
    public void onExtract(RenderPlayerEvent.Extract event) {
        if (renderer == null) return;
        if (!(event.avatar instanceof Player player)) return;
        String modelName = getModelName(player);
        if (modelName == null) return;
        PenguinRenderState state = renderer.createRenderState(player, event.partialTicks);
        state.modelName = modelName;
        renderer.extractFromAvatar(event.state, state);
        event.replace(renderer, state);
    }

    public String getModelName(Player player) {
        if (player.isInvisible()) return null;

        String modelName = isEnabled() ? "penguin" : null;
        if (player.getGameProfile() != null) {
            CosmeticsManager cosmeticsManager = DungeonsGuide.getDungeonsGuide().getCosmeticsManager();
            List<ActiveCosmetic> activeCosmeticList = cosmeticsManager.getActiveCosmeticByPlayer().get(player.getGameProfile().id());
            if (activeCosmeticList != null) {
                for (ActiveCosmetic activeCosmetic : activeCosmeticList) {
                    CosmeticData cosmeticData = cosmeticsManager.getCosmeticDataMap().get(activeCosmetic.getCosmeticData());
                    if (cosmeticData.getCosmeticType().equals("model")) {
                        modelName = cosmeticData.getData();
                        break;
                    }
                }
            }
        }
        return modelName;
    }
}
