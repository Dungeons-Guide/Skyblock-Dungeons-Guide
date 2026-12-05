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

import com.mojang.blaze3d.platform.InputConstants;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.EditingContext;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomedit.Parameter;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public class ValueEditOffsetPoint extends AnnotatedImportOnlyWidget implements ValueEdit<String> {
    @Getter
    private Parameter parameter;

    @Bind(variableName = "prev")
    public final BindableAttribute<String> prev = new BindableAttribute<>(String.class);
    @Bind(variableName = "x")
    public final BindableAttribute<String> x = new BindableAttribute<>(String.class);
    @Bind(variableName = "y")
    public final BindableAttribute<String> y = new BindableAttribute<>(String.class);
    @Bind(variableName = "z")
    public final BindableAttribute<String> z = new BindableAttribute<>(String.class);
    @Bind(variableName = "newPt")
    public final BindableAttribute<String> newPt = new BindableAttribute<>(String.class);

    @Override
    public void renderWorld(RenderWorldEvent event) {
        RenderUtils.highlightBlock(event.container, ((OffsetPoint)parameter.getPreviousData()).getBlockPos(EditingContext.getEditingContext().getRoom()), new Color(255,0,0,150), event.partialTicks);
        RenderUtils.highlightBlock(event.container, ((OffsetPoint)parameter.getNewData()).getBlockPos(EditingContext.getEditingContext().getRoom()), new Color(0,255,0,150), event.partialTicks);
    }

    @Override
    public void onBlockClicked(BlockPos pos) {
        ((OffsetPoint) parameter.getNewData()).setPosInWorld(EditingContext.getEditingContext().getRoom(), pos);
        update();
    }

    public ValueEditOffsetPoint(final Parameter parameter2) {
        super(Identifier.parse("dungeonsguide:gui/features/roomedit/valueedit/offset_point.gui"));
        this.parameter = parameter2;
        prev.setValue(parameter.getPreviousData().toString());

        x.addOnUpdate((old, neu) -> {
            try {
                ((OffsetPoint) parameter.getNewData()).setX(Integer.parseInt(neu));
                newPt.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getBlock(EditingContext.getEditingContext().getRoom())));
            } catch (Exception e) {}
        });
        y.addOnUpdate((old, neu) -> {
            try {
                ((OffsetPoint) parameter.getNewData()).setY(Integer.parseInt(neu));
                newPt.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getBlock(EditingContext.getEditingContext().getRoom())));
            } catch (Exception e) {}
        });
        z.addOnUpdate((old, neu) -> {
            try {
                ((OffsetPoint) parameter.getNewData()).setZ(Integer.parseInt(neu));
                newPt.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getBlock(EditingContext.getEditingContext().getRoom())));
            } catch (Exception e) {}
        });
        update();
    }

    public void update() {
        OffsetPoint offsetPoint = (OffsetPoint) parameter.getNewData();
        x.setValue(String.valueOf(offsetPoint.getX()));
        y.setValue(String.valueOf(offsetPoint.getY()));
        z.setValue(String.valueOf(offsetPoint.getZ()));
        newPt.setValue(String.valueOf(offsetPoint.getBlock(EditingContext.getEditingContext().getRoom())));
    }

    @On(functionName = "incX")
    public void incX() {
        x.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getX() + (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }
    @On(functionName = "decX")
    public void decX() {
        x.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getX() - (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }
    @On(functionName = "incY")
    public void incY() {
        y.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getY() + (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }
    @On(functionName = "decY")
    public void decY() {
        y.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getY() - (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }
    @On(functionName = "incZ")
    public void incZ() {
        z.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getZ() + (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }
    @On(functionName = "decZ")
    public void decZ() {
        z.setValue(String.valueOf(((OffsetPoint) parameter.getNewData()).getZ() - (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL) ? 5 : 1)));
    }

    @On(functionName = "setToHere")
    public void setToHere() {
        BlockPos pos = Minecraft.getInstance().player.blockPosition();
        ((OffsetPoint)parameter.getNewData()).setPosInWorld(EditingContext.getEditingContext().getRoom(),pos );
        update();
    }

    @Override
    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    public static class Generator implements ValueEditCreator<ValueEditOffsetPoint> {

        @Override
        public ValueEditOffsetPoint createValueEdit(Parameter parameter) {
            return new ValueEditOffsetPoint(parameter);
        }

        @Override
        public Object createDefaultValue(Parameter parameter) {
            return new OffsetPoint(EditingContext.getEditingContext().getRoom(), Minecraft.getInstance().player.blockPosition());
        }

        @Override
        public Object cloneObj(Object object) {
            try {
                return ((OffsetPoint)object).clone();
            } catch (CloneNotSupportedException e) {
                e.printStackTrace();
            }
            assert false;
            return null;
        }
    }
}
