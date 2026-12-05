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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit;


import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui.GuiDungeonRoomEdit;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;

public class EditingContext {

    private static EditingContext editingContext;

    public static void createEditingContext(DungeonRoom dungeonRoom) {
        editingContext = new EditingContext(dungeonRoom);
    }

    public static EditingContext getEditingContext() {
        return editingContext;
    }

    public static void endEditingSession() {
        editingContext = null;
        Minecraft.getInstance().gui.setScreen(null);
    }

    private EditingContext(DungeonRoom dungeonRoom) {
        this.room = dungeonRoom;
        this.guiDungeonRoomEdit = new GuiDungeonRoomEdit(dungeonRoom);
    }

    @Getter
    private final DungeonRoom room;

    @Getter
    private final GuiDungeonRoomEdit guiDungeonRoomEdit;

    @Getter @Setter
    private EditingWorldInteraction worldInteraction;

    public boolean isEditingSecrets() {
        return guiDungeonRoomEdit.isEditingSelected();
    }

    public void endEditing() {
        guiDungeonRoomEdit.endEditing();
    }

    public void open() {
        Minecraft.getInstance().gui.setScreen(new GuiScreenAdapter(new GlobalHUDScale(guiDungeonRoomEdit)));
    }
}
