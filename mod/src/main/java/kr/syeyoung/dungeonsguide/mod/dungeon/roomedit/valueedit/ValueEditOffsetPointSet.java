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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit;

import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPointSet;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui.GuiDungeonAddSet;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui.RoomEditValueRow;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Navigator;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ValueEditOffsetPointSet extends AnnotatedImportOnlyWidget implements ValueEdit<OffsetPointSet> {
    private Parameter parameter;

    @Bind(variableName = "points")
    public final BindableAttribute points = new BindableAttribute<>(WidgetList.class);

    @Getter
    private final List<RoomEditValueRow> MParameters = new ArrayList<RoomEditValueRow>();

    public void delete(OffsetPoint offsetPoint) {
        ((OffsetPointSet)parameter.getNewData()).getOffsetPointList().remove(offsetPoint);
        Iterator<RoomEditValueRow> iterator = MParameters.iterator();
        while (iterator.hasNext()) {
            RoomEditValueRow panel = iterator.next();
            if (panel.getData() == offsetPoint) {
                iterator.remove();
                break;
            }
        }
        points.setValue(new ArrayList<>(MParameters));
    }

    public ValueEditOffsetPointSet(final Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/valueedit/offset_point_set.gui"));
        this.parameter = parameter2;
        for (OffsetPoint offsetPoint : ((OffsetPointSet)parameter.getNewData()).getOffsetPointList()) {
            MParameters.add(new RoomEditValueRow(offsetPoint, buildAddonsFor(offsetPoint)));
        }
        points.setValue(new ArrayList<>(MParameters));
    }

    @On(functionName = "add")
    public void add() {
        OffsetPoint offsetPoint = new OffsetPoint(EditingContext.getEditingContext().getRoom(), Minecraft.getInstance().player.blockPosition());
        MParameters.add(new RoomEditValueRow(offsetPoint, buildAddonsFor(offsetPoint)));
        ((OffsetPointSet)parameter.getNewData()).getOffsetPointList().add(offsetPoint);
        points.setValue(new ArrayList<>(MParameters));
    }

    @On(functionName = "addSet")
    public void addSet() {
        Navigator.getNavigator(getDomElement()).openPage(new GuiDungeonAddSet(ValueEditOffsetPointSet.this));
    }

    public List<Widget> buildAddonsFor(final OffsetPoint offsetPoint) {
        ArrayList<Widget> panels = new ArrayList<Widget>();
        panels.add(new DeleteAddon(offsetPoint));
        return panels;
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    @Override
    public void renderWorld(RenderWorldEvent event) {
        for (OffsetPoint offsetPoint :((OffsetPointSet)parameter.getNewData()).getOffsetPointList()) {
            RenderUtils.highlightBlock(event.container, offsetPoint.getBlockPos(EditingContext.getEditingContext().getRoom()), new Color(0,255,255,50), event.partialTicks);
        }
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
    }

    public void addAll(List<OffsetPoint> blockPoses) {
        ((OffsetPointSet)parameter.getNewData()).getOffsetPointList().addAll(blockPoses);
        for (OffsetPoint blockPose : blockPoses) {
            MParameters.add(new RoomEditValueRow(blockPose, buildAddonsFor(blockPose)));
        }
        points.setValue(new ArrayList<>(MParameters));
    }

    public class DeleteAddon extends AnnotatedImportOnlyWidget {
        private final OffsetPoint offsetPoint;

        public DeleteAddon(OffsetPoint offsetPoint) {
            super(Identifier.parse("dungeonsguide:gui/features/roomedit/valueedit/delete_addon.gui"));
            this.offsetPoint = offsetPoint;
        }

        @On(functionName = "delete")
        public void delete() {
            ValueEditOffsetPointSet.this.delete(offsetPoint);
        }
    }

    public static class Generator implements ValueEditCreator<ValueEditOffsetPointSet> {

        @Override
        public ValueEditOffsetPointSet createValueEdit(Parameter parameter) {
            return new ValueEditOffsetPointSet(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return new OffsetPointSet();
        }

        @Override
        public Object cloneObj(Object object) {
            try {
                return ((OffsetPointSet)object).clone();
            } catch (CloneNotSupportedException e) {
                e.printStackTrace();
            }
            assert false;
            return null;
        }
    }
}
