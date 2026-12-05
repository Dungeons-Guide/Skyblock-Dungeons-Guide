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

package kr.syeyoung.dungeonsguide.mod.render.world;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

public class CompiledBlockMesh implements AutoCloseable {
    private final List<Part> parts;

    private CompiledBlockMesh(List<Part> parts) {
        this.parts = parts;
    }

    // offset: the mesh origin relative to the camera
    public List<Draw> prepare(Vector3fc offset) {
        Matrix4f modelView = RenderSystem.getModelViewMatrixCopy().translate(offset);
        List<Draw> draws = new ArrayList<>();
        for (Part part : parts) {
            PreparedRenderType prepared = part.renderType.prepare();
            draws.add(new Draw(new PreparedRenderType(prepared.pipeline(), prepared.outputTarget(),
                    RenderSystem.getDynamicUniforms().writeTransform(modelView, new Matrix4f()), prepared.scissorState(), prepared.textures()),
                    part.vertices, part.indexCount));
        }
        return draws;
    }

    @Override
    public void close() {
        for (Part part : parts) part.vertices.close();
    }

    private record Part(RenderType renderType, GpuBuffer vertices, int indexCount) {}

    public record Draw(PreparedRenderType renderType, GpuBuffer vertices, int indexCount) {
        public void execute() {
            RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            renderType.drawFromBuffer(vertices, indices.getBuffer(indexCount), indices.type(), 0, 0, indexCount);
        }
    }

    public static class Builder implements AutoCloseable {
        private final BlockPos origin;
        private final RenderType texturedType = DGRenderTypes.texturedQuad(TextureAtlas.LOCATION_BLOCKS);
        private final RenderType coloredType = DGRenderTypes.filledDepthTested();
        private final RenderType distantType = DGRenderTypes.distantBoxSeeThrough();
        private final ByteBufferBuilder texturedBytes = new ByteBufferBuilder(65536);
        private final ByteBufferBuilder coloredBytes = new ByteBufferBuilder(65536);
        private final ByteBufferBuilder distantBytes = new ByteBufferBuilder(65536);
        private final BufferBuilder textured = new BufferBuilder(texturedBytes, texturedType.primitiveTopology(), texturedType.format());
        private final BufferBuilder colored = new BufferBuilder(coloredBytes, coloredType.primitiveTopology(), coloredType.format());
        private final BufferBuilder distant = new BufferBuilder(distantBytes, distantType.primitiveTopology(), distantType.format());
        private final BlockModelRenderState model = new BlockModelRenderState();

        public Builder(BlockPos origin) {
            this.origin = origin;
        }

        public void block(BlockPos pos, BlockState blockState, int color) {
            model.clear();
            Minecraft.getInstance().getModelManager().getBlockModelSet().get(blockState).update(model, blockState, DisplayRenderer.BLOCK_DISPLAY_CONTEXT, 42L);
            PoseStack poseStack = new PoseStack();
            poseStack.translate(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
            model.submit(poseStack, new CapturingSubmitNodeCollector(textured, colored, color), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        }

        public void box(BlockPos pos, int color) {
            box(pos, color, colored, 0, 0, 0);
        }

        // see-through, hidden within 10 blocks of the camera
        public void distantBox(BlockPos pos, int color) {
            box(pos, color, distant, pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
        }

        private void box(BlockPos pos, int color, BufferBuilder consumer, int bx, int by, int bz) {
            float x0 = pos.getX() - origin.getX(), y0 = pos.getY() - origin.getY(), z0 = pos.getZ() - origin.getZ();
            float x1 = x0 + 1, y1 = y0 + 1, z1 = z0 + 1;
            float[][] faces = {
                    {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                    {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1},
                    {x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1},
                    {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
                    {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                    {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1}
            };
            for (float[] face : faces) {
                for (int i = 0; i < 12; i += 3) {
                    consumer.addVertex(face[i], face[i + 1], face[i + 2]).setColor(color).setUv1(bx, bz).setUv2(by, 0);
                }
            }
        }

        public CompiledBlockMesh build() {
            List<Part> parts = new ArrayList<>();
            upload(parts, texturedType, textured.build());
            upload(parts, coloredType, colored.build());
            upload(parts, distantType, distant.build());
            return new CompiledBlockMesh(parts);
        }

        private void upload(List<Part> parts, RenderType renderType, MeshData mesh) {
            if (mesh == null) return;
            try (mesh) {
                GpuBuffer vertices = RenderSystem.getDevice().createBuffer(() -> "Dungeons Guide compiled block mesh", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
                parts.add(new Part(renderType, vertices, mesh.drawState().indexCount()));
            }
        }

        @Override
        public void close() {
            texturedBytes.close();
            coloredBytes.close();
            distantBytes.close();
        }
    }
}
