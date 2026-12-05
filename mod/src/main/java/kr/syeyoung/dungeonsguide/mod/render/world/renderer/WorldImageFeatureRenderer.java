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


package kr.syeyoung.dungeonsguide.mod.render.world.renderer;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kr.syeyoung.dungeonsguide.mod.render.world.DGRenderTypes;
import kr.syeyoung.dungeonsguide.mod.render.world.state.WorldImageRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WorldImageFeatureRenderer extends RenderTypeFeatureRenderer<WorldImageFeatureRenderer.Submit> {
    public static final FeatureRendererType<Submit> TYPE = FeatureRendererType.create("dungeonsguide:world_image");
    private static final float[][] UVS = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};

    // TODO: items or previews in a world image call renderAllFeatures on the dispatcher that is preparing this frame, which throws
    @Override
    protected void buildGroup(FeatureFrameContext context, List<Submit> submits) {
        GpuBufferSlice noFog = Minecraft.getInstance().gameRenderer.fogRenderer.getBuffer(FogRenderer.FogMode.NONE);
        for (Submit submit : submits) {
            WorldImageRenderState state = submit.state();
            state.prepare(noFog);
            VertexConsumer consumer = getVertexBuilder(state.depth ? DGRenderTypes.image(state.texture) : DGRenderTypes.imageSeeThrough(state.texture));
            for (int i = 0; i < 4; i++) {
                Vec3 corner = state.corners[i];
                consumer.addVertex(submit.pose(), (float) (corner.x - submit.camera().x), (float) (corner.y - submit.camera().y), (float) (corner.z - submit.camera().z))
                        .setUv(UVS[i][0], UVS[i][1]).setColor(-1);
            }
        }
    }

    public record Submit(PoseStack.Pose pose, WorldImageRenderState state, Vec3 camera) implements SubmitNode {
        @Override
        public FeatureRendererType<Submit> featureType() {
            return TYPE;
        }
    }
}
