/*
 *     Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 *     Copyright (C) 2026  cyoung06 (syeyoung)
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as published
 *     by the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui;

import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.panes.DynamicEditor;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Navigator;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import lombok.Getter;
import net.minecraft.resources.Identifier;

public class RoomEditParameterRow extends AnnotatedImportOnlyWidget {
    @Bind(variableName = "name")
    public final BindableAttribute<String> name = new BindableAttribute<>(String.class);
    @Bind(variableName = "data")
    public final BindableAttribute<String> data = new BindableAttribute<>(String.class);

    @Getter
    private final Parameter parameter;
    private final DynamicEditor dynamicEditor;

    public RoomEditParameterRow(Parameter parameter, DynamicEditor dynamicEditor) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/parameter_row.gui"));
        this.parameter = parameter;
        this.dynamicEditor = dynamicEditor;
    }

    @Override
    public void onMount() {
        name.setValue(parameter.getName());
        data.setValue(parameter.getNewData() != null ? parameter.getNewData().toString() : "-empty-");
    }

    @On(functionName = "edit")
    public void edit() {
        Navigator.getNavigator(getDomElement()).openPage(new GuiDungeonParameterEdit(this, dynamicEditor));
    }
}
