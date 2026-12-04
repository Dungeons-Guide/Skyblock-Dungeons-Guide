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

import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.panes.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import lombok.Getter;
import net.minecraft.resources.Identifier;

public class GuiDungeonRoomEdit extends AnnotatedImportOnlyWidget {

    @Bind(variableName = "tab")
    public final BindableAttribute<String> tab = new BindableAttribute<>(String.class, "General");

    @Bind(variableName = "general")
    public final BindableAttribute<Widget> general = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "match")
    public final BindableAttribute<Widget> match = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "secrets")
    public final BindableAttribute<Widget> secrets = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "action")
    public final BindableAttribute<Widget> action = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "test")
    public final BindableAttribute<Widget> test = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "procParams")
    public final BindableAttribute<Widget> procParams = new BindableAttribute<>(Widget.class);

    @Getter
    private final SecretEditPane sep;

    public GuiDungeonRoomEdit(DungeonRoom room) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/roomedit.gui"));
        general.setValue(new GeneralEditPane(room));
        match.setValue(new RoomDataDisplayPane(room));
        secrets.setValue(sep = new SecretEditPane(room));
        action.setValue(new ActionDisplayPane(room));
        test.setValue(new RoommatchingPane(room));
        procParams.setValue(new ProcessorParameterEditPane(room));
    }

    public boolean isEditingSelected() {
        return "Secrets".equals(tab.getValue());
    }
    public void endEditing() {
        tab.setValue("General");
    }

    @On(functionName = "general")
    public void general() {
        tab.setValue("General");
    }
    @On(functionName = "match")
    public void match() {
        tab.setValue("Match");
    }
    @On(functionName = "secrets")
    public void secrets() {
        tab.setValue("Secrets");
    }
    @On(functionName = "action")
    public void action() {
        tab.setValue("Action");
    }
    @On(functionName = "test")
    public void test() {
        tab.setValue("Test");
    }
    @On(functionName = "procParams")
    public void procParams() {
        tab.setValue("ProcParams");
    }
}
