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

import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public class ValueEditString extends AnnotatedImportOnlyWidget implements ValueEdit<String> {
    private Parameter parameter;

    @Bind(variableName = "prev")
    public final BindableAttribute<String> prev = new BindableAttribute<>(String.class);
    @Bind(variableName = "value")
    public final BindableAttribute<String> value = new BindableAttribute<>(String.class);

    public ValueEditString(Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/valueedit/string.gui"));
        this.parameter = parameter2;
        prev.setValue(parameter.getPreviousData().toString());

        value.setValue((String) parameter.getNewData());
        value.addOnUpdate((old, neu) -> parameter.setNewData(neu));
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    @Override
    public void renderWorld(RenderWorldEvent event) {
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
    }

    public static class Generator implements ValueEditCreator<ValueEditString> {

        @Override
        public ValueEditString createValueEdit(Parameter parameter) {
            return new ValueEditString(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return "default";
        }

        @Override
        public Object cloneObj(Object object) {
            return object;
        }
    }
}
