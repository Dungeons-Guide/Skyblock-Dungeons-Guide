/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2023  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.widget;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.api.playerprofile.PlayerProfile;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.MinecraftTooltip;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.PopupMgr;
import kr.syeyoung.dungeonsguide.mod.gui.layouter.Layouter;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.ConstraintBox;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.Size;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.Renderer;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public class WidgetPlayerInventory extends Widget implements Renderer, Layouter {
    @Override
    public List<Widget> build(DomElement buildContext) {
        return Collections.emptyList();
    }

    @Override
    public Size layout(DomElement buildContext, ConstraintBox constraintBox) {
        return new Size(164, 74);
    }

    public WidgetPlayerInventory(PlayerProfile profile) {
        this.playerProfile = profile;
    }
    private PlayerProfile playerProfile;

    public void setPlayerProfile(PlayerProfile playerProfile) {
        this.playerProfile = playerProfile;
    }

    @Override
    public void doRender(float partialTicks, RenderingContext context, DomElement buildContext) {
        context.drawRect(0, 0, 164, 74, 0xFF000000);

        if (playerProfile.getInventory() != null) {
            for (int i = 0; i < playerProfile.getInventory().length; i++) {
                int x = (i % 9) * 18 + 1;
                int y = (i / 9) * 18 + 1;
                context.drawRect(x, y, x + 18, y + 18, 0xFF000000);
                context.drawRect(x + 1, y + 1, x + 17, y + 17, 0xFF666666);

                ItemStack stack = playerProfile.getInventory()[(i + 9) % 36];
                if (stack != null)
                    context.drawItem(stack, (i % 9) * 18 + 2, (i / 9) * 18 + 2);
            }
        } else {
            context.drawRect(1, 1, 162, 72, 0xFF666666);
            context.drawSplitString("Player has disabled Inventory API", 6, 6, 142, -1);
        }
    }



    private final MinecraftTooltip tooltip = new MinecraftTooltip();
    private boolean tooltipOpen;
    @Override
    public boolean mouseMoved(int absMouseX, int absMouseY, double relMouseX, double relMouseY, boolean childHandled) {
        List<Component> toHover = null;
        if (getDomElement().getAbsBounds().contains(absMouseX, absMouseY) && playerProfile.getInventory() != null) {
            ItemStack toHoverStack = null;
            for (int i = 0; i < playerProfile.getInventory().length; i++) {
                int x = (i % 9) * 18 + 1;
                int y = (i / 9) * 18 + 1;
                if (x <= relMouseX && relMouseX < x + 18 && y <= relMouseY && relMouseY < y + 18) {
                    toHoverStack = playerProfile.getInventory()[(i + 9) % 36];
                }
            }


            if (toHoverStack != null) {
                toHover = toHoverStack.getTooltipLines(Item.TooltipContext.of(Minecraft.getInstance().level), Minecraft.getInstance().player,
                Minecraft.getInstance().options.advancedItemTooltips ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL);
            }
        }

        if (toHover != null)
            tooltip.setTooltip(toHover);

        if (toHover == null && tooltipOpen) {
            PopupMgr.getPopupMgr(getDomElement())
                    .closePopup(tooltip, null);
            tooltipOpen = false;
        } else if (toHover != null && !tooltipOpen) {
            tooltipOpen = true;
            PopupMgr.getPopupMgr(getDomElement())
                    .openPopup(tooltip, (a) -> {
                        tooltipOpen = false;
                    });
        }
        return true;
    }

    @Override
    public void mouseExited(int absMouseX, int absMouseY, double relMouseX, double relMouseY) {
        if (tooltipOpen) {
            PopupMgr.getPopupMgr(getDomElement())
                    .closePopup(tooltip, null);
            tooltipOpen = false;
        }
    }

    @Override
    public void onUnmount() {
        if (tooltipOpen) {
            PopupMgr.getPopupMgr(getDomElement())
                    .closePopup(tooltip, null);
            tooltipOpen = false;
        }
        super.onUnmount();
    }
}
