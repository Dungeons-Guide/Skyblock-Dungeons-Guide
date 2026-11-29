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

package kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.widget;

import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.DataRendererRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.IDataRenderer;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.layouter.Layouter;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.ConstraintBox;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.Size;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.Renderer;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.awt.*;
import java.util.Collections;
import java.util.List;

public class WidgetDataRendererEditorEntry extends Widget implements Layouter, Renderer {
    @Getter
    private final String id;
    private final IDataRenderer dataRenderer;
    private final WidgetDataRendererEditor editor;
    private final int handleColor;
    private final int handleWidth = Minecraft.getInstance().font.width("==");

    public WidgetDataRendererEditorEntry(String id, WidgetDataRendererEditor editor, int handleColor) {
        this.id = id;
        this.dataRenderer = DataRendererRegistry.getDataRenderer(id);
        this.editor = editor;
        this.handleColor = handleColor;
    }

    @Override
    public List<Widget> build(DomElement buildContext) {
        return Collections.emptyList();
    }

    private Dimension getContentDimension() {
        if (dataRenderer != null) return dataRenderer.getDimension();
        Font font = Minecraft.getInstance().font;
        return new Dimension(Math.max(font.width("Couldn't find Datarenderer"), font.width(id)), font.lineHeight * 2);
    }

    @Override
    public Size layout(DomElement buildContext, ConstraintBox constraintBox) {
        Dimension dim = getContentDimension();
        return new Size(
                Layouter.clamp(handleWidth + 1 + dim.width, constraintBox.getMinWidth(), constraintBox.getMaxWidth()),
                Layouter.clamp(dim.height, constraintBox.getMinHeight(), constraintBox.getMaxHeight())
        );
    }

    @Override
    public void doRender(float partialTicks, RenderingContext context, DomElement buildContext) {
        Font font = Minecraft.getInstance().font;
        Dimension dim = getContentDimension();
        context.drawRect(0, 0, handleWidth, dim.height - 1, handleColor);
        context.drawString("=", font.width("=") / 2f, (dim.height - font.lineHeight) / 2f, 0xFFFFFFFF, false);

        context.pose().pushMatrix();
        context.pose().translate(handleWidth + 1, 0);
        if (dataRenderer == null) {
            context.drawString("Couldn't find Datarenderer", 0, 0, 0xFFFF0000, false);
            context.drawString(id, 0, font.lineHeight, 0xFFFF0000, false);
        } else {
            dataRenderer.renderDummy(context);
        }
        context.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int mouseButton, boolean childHandled) {
        if (childHandled || editor == null) return false;
        if (relMouseX > handleWidth) return false;
        editor.pickUp(this, absMouseX, absMouseY);
        return true;
    }
}
