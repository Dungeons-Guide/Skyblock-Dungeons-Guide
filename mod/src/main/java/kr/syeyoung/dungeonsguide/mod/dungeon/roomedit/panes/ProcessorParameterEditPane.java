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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.panes;

import kr.syeyoung.dungeonsguide.mod.dungeon.data.DungeonRoomInfo;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui.RoomEditParameterRow;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEditCreator;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEditRegistry;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProcessorParameterEditPane extends AnnotatedImportOnlyWidget implements DynamicEditor {
    private final DungeonRoom dungeonRoom;

    @Bind(variableName = "parameters")
    public final BindableAttribute parameterWidgets = new BindableAttribute<>(WidgetList.class);
    @Bind(variableName = "createText")
    public final BindableAttribute<String> createText = new BindableAttribute<>(String.class, "Create New Parameter");

    private final List<RoomEditParameterRow> parameters = new ArrayList<RoomEditParameterRow>();

    public ProcessorParameterEditPane(DungeonRoom dungeonRoom) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/parameter_list.gui"));
        this.dungeonRoom = dungeonRoom;
        buildElements();
    }

    public void buildElements() {
        for (Map.Entry<String, Object> en : dungeonRoom.getDungeonRoomInfo().getProperties().entrySet()) {
            ValueEditCreator vec = ValueEditRegistry.getValueEditMap(en.getValue() == null ? "null" :en.getValue().getClass().getName());
            parameters.add(new RoomEditParameterRow(new Parameter(en.getKey(), vec.cloneObj(en.getValue()), vec.cloneObj(en.getValue())), this));
        }
        parameterWidgets.setValue(new ArrayList<>(parameters));
    }

    @On(functionName = "create")
    public void create() {
        parameters.add(new RoomEditParameterRow(new Parameter(UUID.randomUUID().toString(), null, null), ProcessorParameterEditPane.this));
        parameterWidgets.setValue(new ArrayList<>(parameters));
    }

    @On(functionName = "save")
    public void save() {
        DungeonRoomInfo dungeonRoomInfo = dungeonRoom.getDungeonRoomInfo();
        dungeonRoomInfo.getProperties().clear();
        for (RoomEditParameterRow parameter : parameters) {
            Parameter real = parameter.getParameter();
            ValueEditCreator vec = ValueEditRegistry.getValueEditMap(real.getNewData() == null ? "null" :real.getNewData().getClass().getName());
            real.setPreviousData(vec.cloneObj(real.getNewData()));
            dungeonRoomInfo.getProperties().put(real.getName(), real.getNewData());
        }
    }

    public void delete(RoomEditParameterRow parameter) {
        parameters.remove(parameter);
        parameterWidgets.setValue(new ArrayList<>(parameters));
    }

    @Override
    public List<String> allowedClass() {
        return ValueEditRegistry.getClassesSupported();
    }
}
