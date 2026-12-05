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

import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class ValueEditInteger extends AnnotatedImportOnlyWidget implements ValueEdit<Integer> {
    private Parameter parameter;

    @Bind(variableName = "prev")
    public final BindableAttribute<String> prev = new BindableAttribute<>(String.class);
    @Bind(variableName = "value")
    public final BindableAttribute<String> value = new BindableAttribute<>(String.class);

    private int data;

    public ValueEditInteger(Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/valueedit/number.gui"));
        this.parameter = parameter2;
        prev.setValue(parameter.getPreviousData().toString());

        data = (Integer) parameter.getNewData();
        value.setValue(String.valueOf(data));
        value.addOnUpdate((old, neu) -> {
            try {
                data = Integer.parseInt(neu);
                parameter.setNewData(data);
            } catch (Exception e) {}
        });
    }

    @On(functionName = "inc")
    public void inc() {
        value.setValue(String.valueOf(data + (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }

    @On(functionName = "dec")
    public void dec() {
        value.setValue(String.valueOf(data - (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    @Override
    public void renderWorld(RenderWorldEvent event) {
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
    }

    public static class Generator implements ValueEditCreator<ValueEditInteger> {

        @Override
        public ValueEditInteger createValueEdit(Parameter parameter) {
            return new ValueEditInteger(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return 0;
        }

        @Override
        public Object cloneObj(Object object) {
            return object;
        }
    }
}
