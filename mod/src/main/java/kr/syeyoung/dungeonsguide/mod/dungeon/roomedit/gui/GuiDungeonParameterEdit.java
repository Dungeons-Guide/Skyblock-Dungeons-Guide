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
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.panes.DynamicEditor;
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
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.List;

public class GuiDungeonParameterEdit extends AnnotatedImportOnlyWidget implements EditingWorldInteraction {

    @Bind(variableName = "name")
    public final BindableAttribute<String> name = new BindableAttribute<>(String.class);
    @Bind(variableName = "classSelection")
    public final BindableAttribute<String> classSelectionText = new BindableAttribute<>(String.class);
    @Bind(variableName = "valueEdit")
    public final BindableAttribute<Widget> valueEditWidget = new BindableAttribute<>(Widget.class);

    private final Parameter parameter;
    private final RoomEditParameterRow parameterRow;
    private final DynamicEditor processorParameterEditPane;

    private String classSelection;

    @Getter
    private ValueEdit valueEdit;

    public GuiDungeonParameterEdit(final RoomEditParameterRow parameter2, final DynamicEditor processorParameterEditPane) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/parameter_edit.gui"));
        this.parameterRow = parameter2;
        this.processorParameterEditPane = processorParameterEditPane;
        this.parameter = parameter2.getParameter();

        name.setValue(parameter.getName());
        name.addOnUpdate((old, neu) -> parameter.setName(neu));

        classSelection = parameter.getNewData() == null ?"null" : parameter.getNewData().getClass().getName();
        updateClassSelection();
    }

    @On(functionName = "prevClass")
    public void prevClass() {
        List<String> allowed = processorParameterEditPane.allowedClass();
        classSelection = allowed.get((allowed.indexOf(classSelection) + allowed.size() - 1) % allowed.size());
        updateClassSelection();
    }

    @On(functionName = "nextClass")
    public void nextClass() {
        List<String> allowed = processorParameterEditPane.allowedClass();
        classSelection = allowed.get((allowed.indexOf(classSelection) + 1) % allowed.size());
        updateClassSelection();
    }

    public void updateClassSelection() {
        String[] split = classSelection.split("\\.");
        classSelectionText.setValue(split[split.length - 1]);

        ValueEditCreator valueEditCreator = ValueEditRegistry.getValueEditMap(classSelection);
        if (!classSelection.equals(parameter.getNewData() == null ?"null" :parameter.getNewData().getClass().getName())) {
            parameter.setNewData(valueEditCreator.createDefaultValue(parameter));
            parameter.setPreviousData(valueEditCreator.cloneObj(parameter.getNewData()));
        }
        Widget valueEdit = valueEditCreator.createValueEdit(parameter);
        this.valueEdit = (ValueEdit) valueEdit;
        valueEditWidget.setValue(valueEdit);
    }

    @On(functionName = "delete")
    public void delete() {
        processorParameterEditPane.delete(parameterRow);
        Navigator.getNavigator(getDomElement()).goBack();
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
    }
}
