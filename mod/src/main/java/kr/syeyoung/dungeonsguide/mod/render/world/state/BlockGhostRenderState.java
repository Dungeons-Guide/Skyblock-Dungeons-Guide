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

import com.mojang.blaze3d.vertex.PoseStack;
import kr.syeyoung.dungeonsguide.mod.render.world.CompiledBlockMesh;
import kr.syeyoung.dungeonsguide.mod.render.world.RenderState;
import kr.syeyoung.dungeonsguide.mod.render.world.RenderStateSubmitter;
import kr.syeyoung.dungeonsguide.mod.render.world.renderer.BlockGhostFeatureRenderer;
import lombok.AllArgsConstructor;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import org.joml.Vector3f;

@AllArgsConstructor
public class BlockGhostRenderState implements RenderState, RenderStateSubmitter<BlockGhostRenderState> {
    public CompiledBlockMesh mesh;
    public BlockPos origin;

    @Override
    public void submit(BlockGhostRenderState state, CameraRenderState camera, PoseStack poseStack, SubmitNodeCollector collector) {
        Vector3f offset = new Vector3f((float) (state.origin.getX() - camera.pos.x), (float) (state.origin.getY() - camera.pos.y), (float) (state.origin.getZ() - camera.pos.z));
        collector.submitCustom(SubmitRenderPhases.TRANSLUCENT_CUSTOM_GEOMETRY, new BlockGhostFeatureRenderer.Submit(state.mesh, offset));
    }
}
