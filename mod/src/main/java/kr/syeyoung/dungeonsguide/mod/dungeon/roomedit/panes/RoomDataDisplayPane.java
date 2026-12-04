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

import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.layouter.Layouter;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.ConstraintBox;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.Size;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.Renderer;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.List;

public class RoomDataDisplayPane extends Widget implements Renderer, Layouter {
    private int offsetX = 0;
    private int offsetY = 0;
    private int selectedX = -1;
    private int selectedY = -1;
    private final DungeonRoom dungeonRoom;

    private double relMouseX = -1;
    private double relMouseY = -1;

    public RoomDataDisplayPane(DungeonRoom dungeonRoom) {
        this.dungeonRoom = dungeonRoom;
    }

    @Override
    public List<Widget> build(DomElement buildContext) {
        return Collections.emptyList();
    }

    @Override
    public Size layout(DomElement buildContext, ConstraintBox constraintBox) {
        return new Size(constraintBox.getMaxWidth(), constraintBox.getMaxHeight());
    }

    @Override
    public void doRender(float partialTicks, RenderingContext context, DomElement buildContext) {
        double width = buildContext.getSize().getWidth();
        double height = buildContext.getSize().getHeight();
        int[][] blocks = dungeonRoom.getDungeonRoomInfo().getBlocks();
        // draw Axis;
        context.drawRect(0,0,10,10,0x77777777);
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 10, 0, width - 10, 10);
        context.drawRect(0,0,width, height, 0x77777777);
        for (int x = 0; x < blocks[0].length; x++) {
            context.drawString(x+"", x * 16 +10 + offsetX, 0, 0xFFFFFFFF, false);
        }
        context.popClip();
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 0, 10, 10, height - 10);
        context.drawRect(0,0,width, height, 0x77777777);
        for (int z = 0; z < blocks.length; z++) {
            context.drawString(z+"", 2, z * 16 + 10 + offsetY, 0xFFFFFFFF, false);
        }
        context.popClip();

        int hoverX = (int) ((relMouseX - offsetX - 10) / 16);
        int hoverY = (int) ((relMouseY - offsetY - 10) / 16);
        // draw Content
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 10, 10, width - 10, height - 10);
        for (int z = 0; z < blocks.length; z++) {
            for (int x = 0; x < blocks[z].length; x++) {
                int data = blocks[z][x];
                if (z == selectedY && x == selectedX){
                    context.drawRect(x *16 +10+offsetX, z *16 +10 + offsetY, x *16 +26 +offsetX, z *16 +26 + offsetY, 0xAA707070);
                } else if (z == hoverY && x == hoverX) {
                    context.drawRect(x *16 +10+offsetX, z *16 +10 + offsetY, x *16 +26 +offsetX, z *16 +26 + offsetY, 0xAA505050);
                }
                BlockState blockState = dungeonRoom.getDungeonRoomInfo().getPaletteState(data);
                if (blockState == null) context.drawString("X", x *16 +10 + offsetX, z *16 +10 + offsetY,0xFFFFFF, false);
                else context.drawItem(new ItemStack(blockState.getBlock()), x * 16 +10 + offsetX, z *16 +10 + offsetY);
            }
        }
        context.popClip();
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        int[][] blocks = dungeonRoom.getDungeonRoomInfo().getBlocks();
        if (selectedX != -1 && selectedY != -1 && selectedY < blocks.length && selectedX < blocks[0].length) {
            dungeonRoom.getDungeonRoomInfo().getBlocks()[selectedY][selectedX] = -1;
        }
        return true;
    }

    private double lastX;
    private double lastY;
    @Override
    public boolean mouseClicked(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int mouseButton, boolean childHandled) {
        if (childHandled) return false;
        getDomElement().obtainFocus();
        lastX = relMouseX;
        lastY = relMouseY;
        selectedX = (int) ((relMouseX - offsetX - 10) / 16);
        selectedY = (int) ((relMouseY - offsetY - 10) / 16);
        return true;
    }

    @Override
    public void mouseClickMove(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int clickedMouseButton, long timeSinceLastClick) {
        offsetX += (int) (relMouseX - lastX);
        offsetY += (int) (relMouseY - lastY);
        lastX = relMouseX;
        lastY = relMouseY;
    }

    @Override
    public boolean mouseMoved(int absMouseX, int absMouseY, double relMouseX0, double relMouseY0, boolean childHandled) {
        relMouseX = relMouseX0;
        relMouseY = relMouseY0;
        return false;
    }
}
