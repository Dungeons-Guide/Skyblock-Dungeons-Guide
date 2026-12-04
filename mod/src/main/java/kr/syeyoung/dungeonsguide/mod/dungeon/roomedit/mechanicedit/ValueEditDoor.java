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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.mechanicedit;

import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPointSet;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.DungeonDoorState.DungeonDoorData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.DungeonDoorState;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.gui.RoomEditValueRow;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEdit;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.valueedit.ValueEditCreator;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ValueEditDoor extends AnnotatedImportOnlyWidget implements ValueEdit<DungeonDoorData> {
    private final DungeonDoorState dummyState;

    private Parameter parameter;

    private final DungeonDoorData dungeonDoor;

    @Bind(variableName = "pointLabel")
    public final BindableAttribute<String> pointLabel = new BindableAttribute<>(String.class, "Wall Points");
    @Bind(variableName = "point")
    public final BindableAttribute<Widget> point = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "text1Label")
    public final BindableAttribute<String> text1Label = new BindableAttribute<>(String.class, "Open Req.");
    @Bind(variableName = "text1")
    public final BindableAttribute<String> text1 = new BindableAttribute<>(String.class);
    @Bind(variableName = "text2Label")
    public final BindableAttribute<String> text2Label = new BindableAttribute<>(String.class, "Close Req.");
    @Bind(variableName = "text2")
    public final BindableAttribute<String> text2 = new BindableAttribute<>(String.class);

    public ValueEditDoor(final Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/mechanicedit/door.gui"));
        this.parameter = parameter2;
        this.dungeonDoor = (DungeonDoorData) parameter2.getNewData();
        this.dummyState = dungeonDoor.createState(EditingContext.getEditingContext().getRoom());

        point.setValue(new RoomEditValueRow(dungeonDoor.getSecretPoint(), Collections.emptyList()));
        text1.setValue(TextUtils.join(dungeonDoor.getOpenPreRequisite(), ","));
        text1.addOnUpdate((old, neu) -> dungeonDoor.setOpenPreRequisite(Arrays.asList(neu.split(","))));
        text2.setValue(TextUtils.join(dungeonDoor.getClosePreRequisite(), ","));
        text2.addOnUpdate((old, neu) -> dungeonDoor.setClosePreRequisite(Arrays.asList(neu.split(","))));
    }

    @On(functionName = "updateOnlyAir")
    public void updateOnlyAir() {
        OffsetPointSet ofs = dungeonDoor.getSecretPoint();
        List<OffsetPoint> filtered = new ArrayList<OffsetPoint>();
        for (OffsetPoint offsetPoint : ofs.getOffsetPointList()) {
            if (!offsetPoint.getBlock(EditingContext.getEditingContext().getRoom()).is(Blocks.AIR)) continue;
            filtered.add(offsetPoint);
        }
        dungeonDoor.getSecretPoint().setOffsetPointList(filtered);
        point.setValue(new RoomEditValueRow(dungeonDoor.getSecretPoint(), Collections.emptyList()));
    }

    @On(functionName = "expand")
    public void expand() {
        // TODO: reads FeatureRoomEdit.getBlockUpdates, filled by FeatureRoomEdit's Load .dgrun (waits for the 26.1 .dgrun format; the 1.8.9 room and schematic loads also added one entry of dispensers / droppers), typed by the excluded FeatureCollectDungeonRooms.RoomInfo.BlockUpdate
        //for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate blockUpdate : FeatureRegistry.ADVANCED_ROOMEDIT.getBlockUpdates()) {
        //    boolean found = false;
        //    for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
        //        if (updatedBlock.getPos().equals(dungeonDoor.getSecretPoint().getOffsetPointList().get(0).getBlockPos(EditingContext.getEditingContext().getRoom()))
        //                && updatedBlock.getBlock().getBlock() == Blocks.air) {
        //            found = true;
        //            break;
        //        }
        //    }
        //    if (found) {
        //        for (FeatureCollectDungeonRooms.RoomInfo.BlockUpdate.BlockUpdateData updatedBlock : blockUpdate.getUpdatedBlocks()) {
        //            OffsetPoint pt = new OffsetPoint(EditingContext.getEditingContext().getRoom(), updatedBlock.getPos());
        //            if (!dungeonDoor.getSecretPoint().getOffsetPointList().contains(pt))
        //                dungeonDoor.getSecretPoint().getOffsetPointList().add(pt);
        //        }
        //    }
        //}
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    @Override
    public void renderWorld(RenderWorldEvent event) {
        dummyState.highlight(event.container, new Color(0, 255, 255, 50), parameter.getName(), event.partialTicks);
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
    }

    public static class Generator implements ValueEditCreator<ValueEditDoor> {

        @Override
        public ValueEditDoor createValueEdit(Parameter parameter) {
            return new ValueEditDoor(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return new DungeonDoorData();
        }

        @Override
        public Object cloneObj(Object object) {
            try {
                return ((DungeonDoorData) object).clone();
            } catch (CloneNotSupportedException e) {
                e.printStackTrace();
            }
            assert false;
            return null;
        }
    }
}
