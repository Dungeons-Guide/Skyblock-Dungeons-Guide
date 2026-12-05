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
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicData;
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

public class SecretEditPane extends AnnotatedImportOnlyWidget implements DynamicEditor {
    private final DungeonRoom dungeonRoom;

    @Bind(variableName = "parameters")
    public final BindableAttribute parameterWidgets = new BindableAttribute<>(WidgetList.class);
    @Bind(variableName = "createText")
    public final BindableAttribute<String> createText = new BindableAttribute<>(String.class, "Create New Mechanic");

    private final List<RoomEditParameterRow> parameters = new ArrayList<RoomEditParameterRow>();
    private final List<String> allowedClasses = new ArrayList<String>();

    public SecretEditPane(DungeonRoom dungeonRoom) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/parameter_list.gui"));
        this.dungeonRoom = dungeonRoom;
        buildElements();
        for (String clazz : ValueEditRegistry.getClassesSupported()) {
            System.out.println(clazz);
            if (clazz.contains("mechanics") || clazz.equals("null")) {
                allowedClasses.add(clazz);
            }
        }
    }

    public void createNewMechanic(String uid, DungeonMechanicData data) {
        parameters.add(new RoomEditParameterRow(new Parameter(uid, data, data), SecretEditPane.this));
        parameterWidgets.setValue(new ArrayList<>(parameters));
    }

    public void buildElements() {
        parameters.clear();
        for (Map.Entry<String, DungeonMechanicData> en : dungeonRoom.getDungeonRoomInfo().getMechanics().entrySet()) {
            ValueEditCreator vec = ValueEditRegistry.getValueEditMap(en.getValue() == null ? "null" :en.getValue().getClass().getName());
            parameters.add(new RoomEditParameterRow(new Parameter(en.getKey(), vec.cloneObj(en.getValue()), vec.cloneObj(en.getValue())), this));
        }
        parameterWidgets.setValue(new ArrayList<>(parameters));
    }

    @On(functionName = "create")
    public void create() {
        createNewMechanic(UUID.randomUUID().toString(), null);
    }

    @On(functionName = "save")
    public void save() {
        DungeonRoomInfo dungeonRoomInfo = dungeonRoom.getDungeonRoomInfo();
        dungeonRoomInfo.getMechanics().clear();
        for (RoomEditParameterRow parameter : parameters) {
            Parameter real = parameter.getParameter();
            ValueEditCreator vec = ValueEditRegistry.getValueEditMap(real.getNewData() == null ? "null" :real.getNewData().getClass().getName());
            real.setPreviousData(vec.cloneObj(real.getNewData()));
            dungeonRoomInfo.getMechanics().put(real.getName(), (DungeonMechanicData) real.getNewData());
        }
    }

    public void delete(RoomEditParameterRow parameter) {
        parameters.remove(parameter);
        parameterWidgets.setValue(new ArrayList<>(parameters));
    }

    @Override
    public List<String> allowedClass() {
        return allowedClasses;
    }
}
