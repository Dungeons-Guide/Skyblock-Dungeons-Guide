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

import kr.syeyoung.dungeonsguide.mod.dungeon.actions.ActionChangeState;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.tree.ActionDAG;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.tree.ActionDAGBuilder;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.GeneralRoomProcessor;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import net.minecraft.resources.Identifier;

public class ActionDisplayPane extends AnnotatedImportOnlyWidget {
    private final DungeonRoom dungeonRoom;

    @Bind(variableName = "text")
    public final BindableAttribute<String> textField = new BindableAttribute<>(String.class, "");
    @Bind(variableName = "buttonText")
    public final BindableAttribute<String> buttonText = new BindableAttribute<>(String.class, "calculate");
    @Bind(variableName = "display")
    public final BindableAttribute<Widget> displayPane = new BindableAttribute<>(Widget.class);

    public ActionDisplayPane(final DungeonRoom dungeonRoom) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/query_pane.gui"));
        this.dungeonRoom = dungeonRoom;
    }

    @On(functionName = "run")
    public void calculate() {
        try {
            displayPane.setValue(null);
            String text = textField.getValue();
            String target = text.split(":")[0];
            String state = text.split(":")[1];
            ActionChangeState actionChangeState = new ActionChangeState(target, state);
            ActionDAG tree= new ActionDAGBuilder(dungeonRoom).requires(actionChangeState, ((GeneralRoomProcessor) dungeonRoom.getRoomProcessor()).getAlgorithmSetting()).build();
            displayPane.setValue(new ActionTreeDisplayPane(dungeonRoom, tree));
        } catch (Exception t) {
            t.printStackTrace();
        }
    }
}
