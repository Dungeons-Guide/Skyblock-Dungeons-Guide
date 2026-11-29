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

package kr.syeyoung.dungeonsguide.mod.features.richtext.config;

import java.util.List;
import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.MinecraftTooltip;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.PopupMgr;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import net.minecraft.resources.Identifier;

import java.util.Arrays;

public class WidgetHelp extends AnnotatedImportOnlyWidget {
    public WidgetHelp() {
        super(Identifier.parse("dungeonsguide:gui/config/text/help.gui"));
    }

    private static final List<Component> HELP = Arrays.asList(
            Component.literal("Sorry, I tried my best designing this gui to be as intuitive as possible, but it seems like I failed doing so"),
            Component.literal("Toggling the checkbox on the left overrides the inherited settings"),
            Component.literal("And the checkbox on right is actual settings to override as"),
            Component.literal("If checkbox is disabled, the shown value is the value that is currently applied to text"),
            Component.literal("MC Default: means that the color will be calculated based on visible textColor automatically"));

    private final MinecraftTooltip tooltip = new MinecraftTooltip();
    private boolean tooltipOpen;

    @Override
    public void mouseEntered(int absMouseX, int absMouseY, double relMouseX, double relMouseY) {
        if (!tooltipOpen) {
            tooltip.setTooltip(HELP);

            tooltipOpen = true;

            PopupMgr.getPopupMgr(getDomElement())
                    .openPopup(tooltip, (a) -> {
                        tooltipOpen = false;
                    });
        }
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
