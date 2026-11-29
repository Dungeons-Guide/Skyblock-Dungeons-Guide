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
import net.minecraft.client.Minecraft;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.gui.Font;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class DataRendererTalismans extends DataRendererTalismanBase {

    @Override
    public Dimension renderData(RenderingContext context, PlayerProfile playerProfile) {
        String str = "";
        int[] rawData = getTalismanRarityTallies(playerProfile).orElse(null);
        if (rawData != null)
            for (Rarity r : Rarity.values()) {
                str = r.getColor() + rawData[r.getIndex()] +" "+ str;
            }

        Font fr = Minecraft.getInstance().font;
        if (rawData == null)
            context.drawString("§eTalis §cAPI DISABLED", 0,0,-1, false);
        else
            context.drawString("§eTalis §f"+str, 0,0,-1, false);
        return new Dimension(100, fr.lineHeight);
    }

    @Override
    public Dimension renderDummy(RenderingContext context) {
        String str = "";
        for (Rarity r : Rarity.values()) {
            str = r.getColor() + (r.getIndex()+5)*2+" "+str;
        }

        Font fr = Minecraft.getInstance().font;
        context.drawString("§eTalis §f" + str, 0,0,-1, false);
        return new Dimension(100, fr.lineHeight);
    }
    @Override
    public Dimension getDimension() {
        return new Dimension(100, Minecraft.getInstance().font.lineHeight);
    }

    @Override
    public List<Component> onHover(PlayerProfile playerProfile) {
        int[] rawData = getTalismanRarityTallies(playerProfile).orElse(null);
        if (rawData == null) return null;
        List<Component> list = new ArrayList<>();

        for (Rarity r : Rarity.values()) {
            list.add(Component.literal(r.getColor()+r.name()+"§7: §e"+rawData[r.getIndex()]));
        }
        return list;
    }


}
