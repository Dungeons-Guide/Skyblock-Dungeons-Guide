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

import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingWorldInteraction;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEditOffsetPointSet;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Navigator;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GuiDungeonAddSet extends AnnotatedImportOnlyWidget implements EditingWorldInteraction {

    @Bind(variableName = "start")
    public final BindableAttribute<Widget> startValue = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "end")
    public final BindableAttribute<Widget> endValue = new BindableAttribute<>(Widget.class);

    private final ValueEditOffsetPointSet valueEditOffsetPointSet;

    @Getter
    private final OffsetPoint start;
    @Getter
    private final OffsetPoint end;

    private boolean last = false;

    @Override
    public void renderWorld(RenderWorldEvent event) {
        for (OffsetPoint pos:getBlockPoses()) {
            RenderUtils.highlightBlock(event.container, pos.getBlockPos(EditingContext.getEditingContext().getRoom()), new Color(0,255,255,50), event.partialTicks);
        }
        RenderUtils.highlightBlock(event.container, start.getBlockPos(EditingContext.getEditingContext().getRoom()), new Color(255,0,0,100), event.partialTicks);
        RenderUtils.highlightBlock(event.container, end.getBlockPos(EditingContext.getEditingContext().getRoom()), new Color(0,255,0,100), event.partialTicks);
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
        if (last)
            end.setPosInWorld(EditingContext.getEditingContext().getRoom(), pos);
        else
            start.setPosInWorld(EditingContext.getEditingContext().getRoom(), pos);

        last = !last;
    }

    public List<OffsetPoint> getBlockPoses() {
        int minX = Math.min(start.getX(), end.getX());
        int minY = Math.min(start.getY(), end.getY());
        int minZ = Math.min(start.getZ(), end.getZ());
        int maxX = Math.max(start.getX(), end.getX());
        int maxY = Math.max(start.getY(), end.getY());
        int maxZ = Math.max(start.getZ(), end.getZ());

        List<OffsetPoint> offsetPoints = new ArrayList<OffsetPoint>();
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <=maxX; x++) {
                for (int y = maxY; y >= minY; y --) {
                    offsetPoints.add(new OffsetPoint(x,y,z));
                }
            }
        }
        return offsetPoints;
    }

    public void add() {
        valueEditOffsetPointSet.addAll(getBlockPoses());
    }

    public GuiDungeonAddSet(final ValueEditOffsetPointSet processorParameterEditPane) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/add_set.gui"));
        this.valueEditOffsetPointSet = processorParameterEditPane;
        start = new OffsetPoint(EditingContext.getEditingContext().getRoom(), Minecraft.getInstance().player.blockPosition());
        end = new OffsetPoint(EditingContext.getEditingContext().getRoom(), Minecraft.getInstance().player.blockPosition());

        startValue.setValue(new RoomEditValueRow(start, Collections.emptyList()));
        endValue.setValue(new RoomEditValueRow(end, Collections.emptyList()));
    }

    @On(functionName = "add")
    public void addAndBack() {
        add();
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
}
