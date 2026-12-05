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

import com.mojang.blaze3d.vertex.PoseStack;
import kr.syeyoung.dungeonsguide.mod.render.world.CapturingSubmitNodeCollector;
import kr.syeyoung.dungeonsguide.mod.render.world.DGRenderTypes;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

import java.util.List;

public class BlockHighlightFeatureRenderer extends RenderTypeFeatureRenderer<BlockHighlightFeatureRenderer.Submit> {
    public static final FeatureRendererType<Submit> TYPE = FeatureRendererType.create("dungeonsguide:block_highlight");

    @Override
    protected void buildGroup(FeatureFrameContext context, List<Submit> submits) {
        for (Submit submit : submits) build(submit, DGRenderTypes.blockHighlightDepth(), DGRenderTypes.modelHighlightDepth());
        for (Submit submit : submits) build(submit, DGRenderTypes.blockHighlightSeeThrough(), DGRenderTypes.modelHighlightSeeThrough());
    }

    private void build(Submit submit, RenderType blockParts, RenderType models) {
        PoseStack blockPose = new PoseStack();
        blockPose.last().set(submit.pose());
        submit.model().submit(blockPose, new CapturingSubmitNodeCollector(getVertexBuilder(blockParts), null, submit.color()), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        PoseStack modelPose = new PoseStack();
        modelPose.last().set(submit.pose());
        submit.model().submit(modelPose, new CapturingSubmitNodeCollector(null, getVertexBuilder(models), submit.color()), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    }

    public record Submit(PoseStack.Pose pose, BlockModelRenderState model, int color) implements SubmitNode {
        @Override
        public FeatureRendererType<Submit> featureType() {
            return TYPE;
        }
    }
}
