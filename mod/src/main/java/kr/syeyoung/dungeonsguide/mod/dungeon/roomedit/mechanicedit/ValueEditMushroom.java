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

import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.DungeonMushroomState.DungeonMushroomData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.DungeonMushroomState;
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
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.awt.*;
import java.util.Arrays;
import java.util.Collections;

public class ValueEditMushroom extends AnnotatedImportOnlyWidget implements ValueEdit<DungeonMushroomData> {
    private final DungeonMushroomState dummyState;

    private Parameter parameter;

    private final DungeonMushroomData dungeonSecret;

    @Bind(variableName = "pointLabel")
    public final BindableAttribute<String> pointLabel = new BindableAttribute<>(String.class, "Mushroom Point");
    @Bind(variableName = "point")
    public final BindableAttribute<Widget> point = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "point2Label")
    public final BindableAttribute<String> point2Label = new BindableAttribute<>(String.class, "Warp Point");
    @Bind(variableName = "point2")
    public final BindableAttribute<Widget> point2 = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "text1Label")
    public final BindableAttribute<String> text1Label = new BindableAttribute<>(String.class, "Req.");
    @Bind(variableName = "text1")
    public final BindableAttribute<String> text1 = new BindableAttribute<>(String.class);

    public ValueEditMushroom(final Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/mechanicedit/two_points.gui"));
        this.parameter = parameter2;
        this.dungeonSecret = (DungeonMushroomData) parameter2.getNewData();
        this.dummyState = dungeonSecret.createState(EditingContext.getEditingContext().getRoom());

        point.setValue(new RoomEditValueRow(dungeonSecret.getSecretPoint(), Collections.emptyList()));
        point2.setValue(new RoomEditValueRow(dungeonSecret.getTeleportPoint(), Collections.emptyList()));
        text1.setValue(TextUtils.join(dungeonSecret.getPreRequisite(), ","));
        text1.addOnUpdate((old, neu) -> dungeonSecret.setPreRequisite(Arrays.asList(neu.split(","))));
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    @Override
    public void renderWorld(RenderWorldEvent event) {
        dummyState.highlight(event.container, new Color(0, 255, 0, 50), parameter.getName(), event.partialTicks);
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
    }

    public static class Generator implements ValueEditCreator<ValueEditMushroom> {

        @Override
        public ValueEditMushroom createValueEdit(Parameter parameter) {
            return new ValueEditMushroom(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return new DungeonMushroomData();
        }

        @Override
        public Object cloneObj(Object object) {
            try {
                return ((DungeonMushroomData) object).clone();
            } catch (CloneNotSupportedException e) {
                e.printStackTrace();
            }
            assert false;
            return null;
        }
    }
}
