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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui;

import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingWorldInteraction;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEdit;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEditCreator;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEditRegistry;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Navigator;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.List;

public class GuiDungeonValueEdit extends AnnotatedImportOnlyWidget implements EditingWorldInteraction {

    @Bind(variableName = "valueEdit")
    public final BindableAttribute<Widget> valueEditWidget = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "addons")
    public final BindableAttribute addons = new BindableAttribute<>(WidgetList.class);

    @Getter
    private ValueEdit valueEdit;

    public GuiDungeonValueEdit(final Object object, final List<Widget> addons) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/value_edit.gui"));
        this.addons.setValue(addons);

        ValueEditCreator valueEditCreator = ValueEditRegistry.getValueEditMap(object == null ?"null":object.getClass().getName());
        Widget valueEdit = valueEditCreator.createValueEdit(new Parameter("", object, object));
        this.valueEdit = (ValueEdit) valueEdit;
        valueEditWidget.setValue(valueEdit);
    }

    @On(functionName = "back")
    public void back() {
        Navigator.getNavigator(getDomElement()).goBack();
    }

    @Override
    public void onMount() {
        EditingContext.getEditingContext().setWorldInteraction(this);
    }

    @Override
    public void onUnmount() {
        super.onUnmount();
        EditingContext.getEditingContext().setWorldInteraction(null);
    }

    @Override
    public void renderWorld(RenderWorldEvent event) {
        if (valueEdit == null) return;
        valueEdit.renderWorld(event);
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
        if (valueEdit == null) return;
        valueEdit.onBlockClicked(pos);
    }
}
