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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit;

import kr.syeyoung.dungeonsguide.mod.config.types.AColor;
import kr.syeyoung.dungeonsguide.mod.config.types.coloredit.ColorEditPopup;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.awt.*;

public class ValueEditColor extends AnnotatedImportOnlyWidget implements ValueEdit<Color> {
    private Parameter parameter;

    @Bind(variableName = "prevColor")
    public final BindableAttribute<Integer> prevColor = new BindableAttribute<>(Integer.class);
    @Bind(variableName = "newColor")
    public final BindableAttribute<Integer> newColor = new BindableAttribute<>(Integer.class);
    @Bind(variableName = "colorEdit")
    public final BindableAttribute<Widget> colorEdit = new BindableAttribute<>(Widget.class);

    public final BindableAttribute<AColor> color = new BindableAttribute<>(AColor.class);

    @Override
    public void renderWorld(RenderWorldEvent event) {
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
    }

    public ValueEditColor(final Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/valueedit/color.gui"));
        this.parameter = parameter2;
        prevColor.setValue(((Color) parameter2.getPreviousData()).getRGB());

        color.addOnUpdate((old, neu) -> {
            parameter.setNewData(new Color(neu.getRGB() & 0xffffff));
            newColor.setValue(neu.getRGB());
        });
        color.setValue(new AColor(((Color) parameter.getNewData()).getRGB(), true));

        colorEdit.setValue(new ColorEditPopup(color));
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    public static class Generator implements ValueEditCreator<ValueEditColor> {

        @Override
        public ValueEditColor createValueEdit(Parameter parameter) {
            return new ValueEditColor(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return Color.red;
        }

        @Override
        public Object cloneObj(Object object) {
            return object;
        }
    }
}
