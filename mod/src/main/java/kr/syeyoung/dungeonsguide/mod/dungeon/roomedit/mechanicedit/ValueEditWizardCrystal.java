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

import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.DungeonWizardCrystalState.DungeonWizardCrystalData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.DungeonWizardCrystalState;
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

public class ValueEditWizardCrystal extends AnnotatedImportOnlyWidget implements ValueEdit<DungeonWizardCrystalData> {
    private final DungeonWizardCrystalState dummyState;

    private Parameter parameter;

    private final DungeonWizardCrystalData dungeonLever;

    @Bind(variableName = "pointLabel")
    public final BindableAttribute<String> pointLabel = new BindableAttribute<>(String.class, "Secret Point");
    @Bind(variableName = "point")
    public final BindableAttribute<Widget> point = new BindableAttribute<>(Widget.class);
    @Bind(variableName = "text1Label")
    public final BindableAttribute<String> text1Label = new BindableAttribute<>(String.class, "Req.");
    @Bind(variableName = "text1")
    public final BindableAttribute<String> text1 = new BindableAttribute<>(String.class);

    public ValueEditWizardCrystal(final Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/mechanicedit/point.gui"));
        this.parameter = parameter2;
        this.dungeonLever = (DungeonWizardCrystalData) parameter2.getNewData();
        this.dummyState = dungeonLever.createState(EditingContext.getEditingContext().getRoom());

        point.setValue(new RoomEditValueRow(dungeonLever.getSecretPoint(), Collections.emptyList()));
        text1.setValue(TextUtils.join(dungeonLever.getPreRequisite(), ","));
        text1.addOnUpdate((old, neu) -> dungeonLever.setPreRequisite(Arrays.asList(neu.split(","))));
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

    public static class Generator implements ValueEditCreator<ValueEditWizardCrystal> {

        @Override
        public ValueEditWizardCrystal createValueEdit(Parameter parameter) {
            return new ValueEditWizardCrystal(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return new DungeonWizardCrystalData();
        }

        @Override
        public Object cloneObj(Object object) {
            try {
                return ((DungeonWizardCrystalData) object).clone();
            } catch (CloneNotSupportedException e) {
                e.printStackTrace();
            }
            assert false;
            return null;
        }
    }
}
