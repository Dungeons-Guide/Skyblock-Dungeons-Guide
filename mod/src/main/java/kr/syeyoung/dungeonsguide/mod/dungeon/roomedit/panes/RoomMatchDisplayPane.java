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
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoomInfoRegistry;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.MinecraftTooltip;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.PopupMgr;
import kr.syeyoung.dungeonsguide.mod.gui.layouter.Layouter;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.ConstraintBox;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.Size;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.Renderer;
import kr.syeyoung.dungeonsguide.mod.gui.renderer.RenderingContext;
import kr.syeyoung.dungeonsguide.mod.utils.ArrayUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class RoomMatchDisplayPane extends Widget implements Renderer, Layouter {
    private int offsetX = 0;
    private int offsetY = 0;

    private final DungeonRoom dungeonRoom;

    private final DungeonRoomInfo currentInfo;
    private final DungeonRoomInfo targetInfo;
    private final int[][] currentBlocks;
    private int[][] targetBlocks;

    public RoomMatchDisplayPane(DungeonRoom dungeonRoom, UUID uid, int rotation) {
        this.dungeonRoom = dungeonRoom;

        currentInfo = dungeonRoom.getRoomMatcher().createNew();
        currentBlocks = currentInfo.getBlocks();
        targetInfo = DungeonRoomInfoRegistry.getByUUID(uid);
        targetBlocks = targetInfo.getBlocks();
        for (int i = 0; i < rotation; i++)
            targetBlocks = ArrayUtils.rotateCounterClockwise(targetBlocks);
    }

    private final MinecraftTooltip mTooltip = new MinecraftTooltip();
    private boolean tooltipOpen;
    private double relMouseX = -1;
    private double relMouseY = -1;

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
        double boundWidth = buildContext.getSize().getWidth();
        double boundHeight = buildContext.getSize().getHeight();
        int height = Math.max(currentBlocks.length, targetBlocks.length);
        int width = Math.max(currentBlocks[0].length, targetBlocks[0].length);
        // draw Axis;
        context.drawRect(0,0,10,10,0x77777777);
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 10, 0, boundWidth - 10, 10);
        context.drawRect(0,0,boundWidth, boundHeight, 0x77777777);
        for (int x = 0; x < width; x++) {
            context.drawString(x+"", x * 16 +10 + offsetX, 0, 0xFFFFFFFF, false);
        }
        context.popClip();
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 0, 10, 10, boundHeight - 10);
        context.drawRect(0,0,boundWidth, boundHeight, 0x77777777);
        for (int z = 0; z < height; z++) {
            context.drawString(z+"", 2, z * 16 + 10 + offsetY, 0xFFFFFFFF, false);
        }
        context.popClip();

        int hoverX = (int) ((relMouseX - offsetX - 10) / 16);
        int hoverY = (int) ((relMouseY - offsetY - 10) / 16);
        // draw Content
        context.pushClip(buildContext.getAbsBounds(), buildContext.getSize(), 10, 10, boundWidth - 10, boundHeight - 10);
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int data1;
                try { data1 = currentBlocks[z][x]; } catch (Exception e) {
                    data1 = -2;
                }
                int data2;
                try { data2 = targetBlocks[z][x]; } catch (Exception e) {
                    data2 = -2;
                }
                BlockState state1 = data1 >= 0 ? currentInfo.getPaletteState(data1) : null;
                BlockState state2 = data2 >= 0 ? targetInfo.getPaletteState(data2) : null;

                if (z == hoverY && x == hoverX) {
                    context.drawRect(x *16 +10+offsetX, z *16 +10 + offsetY, x *16 +26 +offsetX, z *16 +26 + offsetY, 0xAA505050);
                }

                if (data1 >= 0 && data2 >= 0 ? Objects.equals(state1, state2) : data1 == data2) {
                    if (state1 != null) context.drawItem(new ItemStack(state1.getBlock()), x * 16 +10 + offsetX, z *16 +10 + offsetY);
                } else if (data2 == -1 || data1 == -1) {
                    BlockState shown = data1 == -1 ? state2 : state1;
                    if (shown != null) context.drawItem(new ItemStack(shown.getBlock()), x * 16 +10 + offsetX, z *16 +10 + offsetY);
                    context.drawString("S", x *16 +10 + offsetX, z *16 +10 + offsetY,0xFFFFFF00, false);
                } else {
                    context.drawString("N", x *16 +10 + offsetX, z *16 +10 + offsetY,0xFFFF0000, false);
                }
            }
        }
        context.popClip();
    }

    @Override
    public boolean mouseMoved(int absMouseX, int absMouseY, double relMouseX0, double relMouseY0, boolean childHandled) {
        relMouseX = relMouseX0;
        relMouseY = relMouseY0;

        int height = Math.max(currentBlocks.length, targetBlocks.length);
        int width = Math.max(currentBlocks[0].length, targetBlocks[0].length);
        int hoverX = (int) ((relMouseX - offsetX - 10) / 16);
        int hoverY = (int) ((relMouseY - offsetY - 10) / 16);
        if (relMouseX < 10 || relMouseY < 10 || hoverX < 0 || hoverY < 0 || hoverX >= width || hoverY >= height) {
            if (tooltipOpen) PopupMgr.getPopupMgr(getDomElement()).closePopup(mTooltip, null);
            tooltipOpen = false;
            return true;
        }

        int data1;
        try { data1 = currentBlocks[hoverY][hoverX]; } catch (Exception e) {
            data1 = -2;
        }
        int data2;
        try { data2 = targetBlocks[hoverY][hoverX]; } catch (Exception e) {
            data2 = -2;
        }
        String found = data1 >= 0 ? String.valueOf(currentInfo.getPaletteState(data1)) : String.valueOf(data1);
        String expected = data2 >= 0 ? String.valueOf(targetInfo.getPaletteState(data2)) : String.valueOf(data2);
        if (!tooltipOpen) {
            tooltipOpen = true;
            PopupMgr.getPopupMgr(getDomElement()).openPopup(mTooltip, a -> {});
        }
        mTooltip.setTooltip(Collections.singletonList(Component.literal("Expected "+expected +" But found "+found)));
        return true;
    }

    @Override
    public void mouseExited(int absMouseX, int absMouseY, double relMouseX, double relMouseY) {
        if (tooltipOpen)
            PopupMgr.getPopupMgr(getDomElement()).closePopup(mTooltip, null);
        tooltipOpen = false;
    }

    @Override
    public void onUnmount() {
        if (tooltipOpen)
            PopupMgr.getPopupMgr(getDomElement()).closePopup(mTooltip, null);
        tooltipOpen = false;
    }

    private double lastX;
    private double lastY;
    @Override
    public boolean mouseClicked(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int mouseButton, boolean childHandled) {
        if (childHandled) return false;
        getDomElement().obtainFocus();
        lastX = relMouseX;
        lastY = relMouseY;
        return true;
    }

    @Override
    public void mouseClickMove(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int clickedMouseButton, long timeSinceLastClick) {
        offsetX += (int) (relMouseX - lastX);
        offsetY += (int) (relMouseY - lastY);
        lastX = relMouseX;
        lastY = relMouseY;
    }
}
