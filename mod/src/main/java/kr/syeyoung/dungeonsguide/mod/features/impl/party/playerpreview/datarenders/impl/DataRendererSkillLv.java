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
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.dataclasses.Skill;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.IDataRenderer;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import kr.syeyoung.dungeonsguide.mod.utils.XPUtils;
import net.minecraft.client.Minecraft;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.gui.Font;

import java.awt.*;
import java.util.Arrays;
import java.util.List;

public class DataRendererSkillLv implements IDataRenderer {
    private final Skill skill;
    public DataRendererSkillLv(Skill skill) {
        this.skill = skill;
    }
    @Override
    public Dimension renderData(RenderingContext context, PlayerProfile playerProfile) {
        Font fr = Minecraft.getInstance().font;
        Double xp = playerProfile.getSkillXp().get(skill);
        if (xp == null) {
            context.drawString(skill.getFriendlyName(), 0,0, 0xFF55ffff, false);
            context.drawString("§cSkill API Disabled", 0, fr.lineHeight,0xFFFFFFFF, false);
        } else {
            XPUtils.XPCalcResult xpCalcResult = XPUtils.getSkillXp(skill, xp);
            context.drawString(skill.getFriendlyName(), 0,0, 0xFF55ffff, false);
            context.drawString(xpCalcResult.getLevel()+"", fr.width(skill.getFriendlyName()+" "),0,0xFFFFFFFF, false);

            context.renderBar(0, fr.lineHeight, 100,xpCalcResult.getRemainingXp() == 0 ? 1 : (float) (xpCalcResult.getRemainingXp() / xpCalcResult.getNextLvXp()));
        }

        return new Dimension(100, fr.lineHeight*2);
    }

    @Override
    public Dimension renderDummy(RenderingContext context) {
        Font fr = Minecraft.getInstance().font;
        context.drawString(skill.getFriendlyName(), 0,0, 0xFF55ffff, false);
        context.drawString("99", fr.width(skill.getFriendlyName()+" "),0,0xFFFFFFFF, false);
        context.renderBar(0, fr.lineHeight, 100,1.0f);
        return new Dimension(100, fr.lineHeight*2);
    }
    @Override
    public Dimension getDimension() {
        return new Dimension(100, Minecraft.getInstance().font.lineHeight*2);
    }

    @Override
    public List<Component> onHover(PlayerProfile playerProfile) {
        Double xp = playerProfile.getSkillXp().get(skill);
        if (xp == null) return null;
        XPUtils.XPCalcResult xpCalcResult = XPUtils.getSkillXp(skill, xp);
        return Arrays.asList(Component.literal("§bCurrent Lv§7: §e"+xpCalcResult.getLevel()),Component.literal("§bExp§7: §e"+ TextUtils.format((long)xpCalcResult.getRemainingXp()) + "§7/§e"+TextUtils.format((long)xpCalcResult.getNextLvXp())), Component.literal("§bTotal Xp§7: §e"+ TextUtils.format(xp.longValue())));
    }
}
