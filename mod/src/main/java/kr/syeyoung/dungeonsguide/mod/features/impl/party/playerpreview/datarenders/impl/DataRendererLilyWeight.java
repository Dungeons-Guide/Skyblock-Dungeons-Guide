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

package kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.impl;


import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.PlayerProfile;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.IDataRenderer;
import net.minecraft.client.Minecraft;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.gui.Font;

import java.awt.*;
import java.util.Arrays;
import java.util.List;

public class DataRendererLilyWeight implements IDataRenderer {
    @Override
    public Dimension renderData(RenderingContext context, PlayerProfile playerProfile) {
        Font fr = Minecraft.getInstance().font;
        if (playerProfile.getLilyWeight() == null)
            context.drawString("§eLily Weight §cAPI DISABLED", 0,0,-1, false);
        else
            context.drawString("§eLily Weight §b"+String.format("%.3f", playerProfile.getLilyWeight().getTotal()), 0,0,-1, false);
        return new Dimension(100, fr.lineHeight);
    }

    @Override
    public Dimension renderDummy(RenderingContext context) {
        Font fr = Minecraft.getInstance().font;
        context.drawString("§eLily Weight §b300", 0,0,-1, false);
        return new Dimension(100, fr.lineHeight);
    }
    @Override
    public Dimension getDimension() {
        return new Dimension(100, Minecraft.getInstance().font.lineHeight);
    }

    @Override
    public List<Component> onHover(PlayerProfile playerProfile) {
        PlayerProfile.LilyWeight lilyWeight= playerProfile.getLilyWeight();
        if (lilyWeight == null) return null;
        return Arrays.asList(
                        Component.literal("§bDungeon Weights§7: §e"+ String.format("%.3f",lilyWeight.getCatacombs_base()+lilyWeight.getCatacombs_master()+lilyWeight.getCatacombs_exp())),
                        Component.literal("   §bCatacomb Completion§7: §e"+String.format("%.3f",lilyWeight.getCatacombs_base())),
                        Component.literal("   §bMaster Completion§7: §e"+String.format("%.3f", lilyWeight.getCatacombs_master())),
                        Component.literal("   §bExperience§7: §e"+String.format("%.3f", lilyWeight.getCatacombs_exp())),
                        Component.literal("§bSkill Weights§7: §e"+ String.format("%.3f", lilyWeight.getSkill_base() + lilyWeight.getSkill_overflow())),
                        Component.literal("   §bSkill Weight§7: §e"+String.format("%.3f", lilyWeight.getSkill_base())),
                        Component.literal("   §bOverflow Weight§7: §e"+String.format("%.3f", lilyWeight.getSkill_overflow())),
                        Component.literal("§bSlayer Weight§7: §e"+String.format("%.3f", lilyWeight.getSlayer())),
                        Component.literal("§bTotal§7: §e"+String.format("%.3f", lilyWeight.getTotal()))
                );
    }
}
