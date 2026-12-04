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

import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Navigator;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import lombok.Getter;
import net.minecraft.resources.Identifier;

import java.util.List;

public class RoomEditValueRow extends AnnotatedImportOnlyWidget {
    @Bind(variableName = "data")
    public final BindableAttribute<String> dataText = new BindableAttribute<>(String.class);

    @Getter
    private final Object data;
    private final List<Widget> addons;

    public RoomEditValueRow(Object data, List<Widget> addons) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/value_row.gui"));
        this.data = data;
        this.addons = addons;
    }

    @Override
    public void onMount() {
        dataText.setValue(data != null ? data.toString() : "-empty-");
    }

    @On(functionName = "edit")
    public void edit() {
        Navigator.getNavigator(getDomElement()).openPage(new GuiDungeonValueEdit(data, addons));
    }
}
