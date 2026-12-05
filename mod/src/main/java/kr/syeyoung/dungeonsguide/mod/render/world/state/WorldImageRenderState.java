/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2026  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.render.world.state;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vertex.PoseStack;
import kr.syeyoung.dungeonsguide.mod.render.gui.DGGuiRenderer;
import kr.syeyoung.dungeonsguide.mod.render.gui.StencilImage;
import kr.syeyoung.dungeonsguide.mod.render.gui.state.DGRenderState;
import kr.syeyoung.dungeonsguide.mod.render.world.RenderState;
import kr.syeyoung.dungeonsguide.mod.render.world.RenderStateSubmitter;
import kr.syeyoung.dungeonsguide.mod.render.world.renderer.WorldImageFeatureRenderer;
import lombok.AllArgsConstructor;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.List;

@AllArgsConstructor
public class WorldImageRenderState implements RenderState, RenderStateSubmitter<WorldImageRenderState> {
    public StencilImage image;
    public Identifier texture;
    public List<DGRenderState> states;
    public int width, height;
    public Vec3[] corners;
    public boolean depth;

    public void prepare(GpuBufferSlice fog) {
        image.ensureSize(width, height);
        DGGuiRenderer.INSTANCE.renderInto(image, states, fog);
    }

    @Override
    public void submit(WorldImageRenderState state, CameraRenderState camera, PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitCustom(state.depth ? SubmitRenderPhases.TRANSLUCENT_CUSTOM_GEOMETRY : SubmitRenderPhases.ALWAYS_ON_TOP,
                new WorldImageFeatureRenderer.Submit(poseStack.last().copy(), state, camera.pos));
    }
}
