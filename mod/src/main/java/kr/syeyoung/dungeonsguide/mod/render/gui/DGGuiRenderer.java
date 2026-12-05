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

package kr.syeyoung.dungeonsguide.mod.render.gui;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import kr.syeyoung.dungeonsguide.mod.render.gui.state.DGRenderState;
import kr.syeyoung.dungeonsguide.mod.render.gui.state.ItemState;
import kr.syeyoung.dungeonsguide.mod.render.gui.state.PictureInPictureState;
import kr.syeyoung.dungeonsguide.mod.render.gui.state.ShaderShapeState;
import kr.syeyoung.dungeonsguide.mod.shader.ShaderUniforms;
import kr.syeyoung.dungeonsguide.mod.render.gui.state.StencilState;
import lombok.AllArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.awt.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

public class DGGuiRenderer implements AutoCloseable {
    public static final DGGuiRenderer INSTANCE = new DGGuiRenderer();

    private final List<Job> queue = new ArrayList<>();
    private final ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(786432);
    private final Map<VertexFormat, MappableRingBuffer> vertexBuffers = new HashMap<>();
    private final Projection projection = new Projection();
    private final ProjectionMatrixBuffer projectionBuffer = new ProjectionMatrixBuffer("dungeonsguide gui");
    private final Map<RenderPipeline, RenderPipeline> maskPipelines = new HashMap<>();
    private final Map<Class<?>, DynamicUniformStorage<ShaderUniforms>> shaderUniforms = new HashMap<>();
    private GuiItemAtlas itemAtlas;
    private int itemAtlasGuiScale;

    private final Map<Class<?>, Supplier<PictureInPictureRenderer<?>>> pictureInPictureFactories = new HashMap<>();
    private final Map<Class<?>, List<PictureInPictureRenderer<?>>> pictureInPictureRenderers = new HashMap<>();
    private final Map<Class<?>, Integer> pictureInPictureUsed = new HashMap<>();

    private DGGuiRenderer() {
        pictureInPictureFactories.put(GuiEntityRenderState.class, () -> new GuiEntityRenderer(Minecraft.getInstance().getEntityRenderDispatcher()));
        pictureInPictureFactories.put(PreviewSceneRenderState.class, PreviewSceneRenderer::new);
    }

    public void submit(StencilImage target, List<DGRenderState> states) {
        queue.add(new Job(target, states));
    }

    public void renderQueued(GpuBufferSlice fog) {
        try {
            for (Job job : queue) {
                renderInto(job.target, job.states, fog);
            }
        } finally {
            queue.clear();
            if (itemAtlas != null) itemAtlas.endFrame();
            pictureInPictureUsed.clear();
            for (DynamicUniformStorage<ShaderUniforms> storage : shaderUniforms.values()) {
                storage.endFrame();
            }
        }
    }

    public void renderInto(StencilImage target, List<DGRenderState> states, GpuBufferSlice fog) {
        prepareItems(states);
        preparePictureInPicture(states);

        List<Step> steps = new ArrayList<>();
        BufferBuilder bufferBuilder = null;
        RenderPipeline batchPipeline = null;
        TextureSetup batchTextures = null;
        Rectangle batchScissor = null;

        for (DGRenderState state : states) {
            if (state instanceof StencilState) {
                if (bufferBuilder != null) recordMesh(steps, bufferBuilder, batchPipeline, batchTextures, batchScissor);
                bufferBuilder = null;
                steps.add(new Step(null, null, null, null, (StencilState) state, 0, null, null, null));
                continue;
            }
            if (state instanceof ShaderShapeState) {
                if (bufferBuilder != null) recordMesh(steps, bufferBuilder, batchPipeline, batchTextures, batchScissor);
                bufferBuilder = null;
                RenderPipeline pipeline = state.stencilMask() ? maskVariant(state.pipeline()) : state.pipeline();
                BufferBuilder shapeBuilder = new BufferBuilder(byteBufferBuilder, pipeline.getPrimitiveTopology(), pipeline.getVertexFormatBinding(0));
                state.buildVertices(shapeBuilder);
                MeshData mesh = shapeBuilder.build();
                if (mesh != null) {
                    Step step = new Step(mesh, pipeline, state.textureSetup(), state.scissor(), null, 0, null, null, null);
                    step.uniforms = ((ShaderShapeState) state).getUniforms();
                    steps.add(step);
                }
                continue;
            }

            if (state instanceof ItemState && ((ItemState) state).getSlot() == null) continue;
            if (state instanceof PictureInPictureState && ((PictureInPictureState) state).getBlit() == null) continue;

            RenderPipeline pipeline = state.stencilMask() ? maskVariant(state.pipeline()) : state.pipeline();
            TextureSetup textures = state.textureSetup();
            Rectangle scissor = state.scissor();
            if (bufferBuilder == null || pipeline != batchPipeline || !textures.equals(batchTextures) || !Objects.equals(scissor, batchScissor)) {
                if (bufferBuilder != null) recordMesh(steps, bufferBuilder, batchPipeline, batchTextures, batchScissor);
                bufferBuilder = new BufferBuilder(byteBufferBuilder, pipeline.getPrimitiveTopology(), pipeline.getVertexFormatBinding(0));
                batchPipeline = pipeline;
                batchTextures = textures;
                batchScissor = scissor;
            }
            state.buildVertices(bufferBuilder);
        }
        if (bufferBuilder != null) recordMesh(steps, bufferBuilder, batchPipeline, batchTextures, batchScissor);

        upload(steps);

        projection.setupOrtho(1000.0F, 11000.0F, target.getWidth(), target.getHeight(), true);
        GpuBufferSlice projectionSlice = projectionBuffer.getBuffer(projection);
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f().setTranslation(0.0F, 0.0F, -11000.0F), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass renderPass = encoder.createRenderPass(() -> "Dungeons Guide gui", target.getColorView(), Optional.of(new Vector4f(0.0F)))) {
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("Projection", projectionSlice);
            renderPass.setUniform("Fog", fog);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);

            GlStateManager._disableScissorTest();
            GL11.glStencilMask(0xFF);
            GL11.glClearStencil(0);
            GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);

            for (Step step : steps) {
                if (step.stencil != null) {
                    applyStencil(step.stencil);
                } else {
                    draw(renderPass, step);
                }
            }
        } finally {
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            for (Step step : steps) {
                if (step.mesh != null) step.mesh.close();
            }
            for (MappableRingBuffer buffer : vertexBuffers.values()) {
                buffer.rotate();
            }
        }
    }

    private void prepareItems(List<DGRenderState> states) {
        Set<Object> itemsInFrame = new HashSet<>();
        for (DGRenderState state : states) {
            if (state instanceof ItemState) itemsInFrame.add(((ItemState) state).getItem().getModelIdentity());
        }
        if (itemsInFrame.isEmpty()) return;

        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        if (itemAtlas != null && itemAtlasGuiScale != guiScale) {
            itemAtlas.close();
            itemAtlas = null;
        }
        int slotTextureSize = 16 * guiScale;
        if (itemAtlas == null || !itemAtlas.tryPrepareFor(itemsInFrame)) {
            int textureSize = GuiItemAtlas.computeTextureSizeFor(slotTextureSize, itemsInFrame.size());
            if (itemAtlas == null || itemAtlas.textureSize() != textureSize) {
                if (itemAtlas != null) itemAtlas.close();
                GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
                itemAtlas = new GuiItemAtlas(gameRenderer.featureRenderDispatcher(), textureSize, slotTextureSize);
                itemAtlasGuiScale = guiScale;
            }
        }
        for (DGRenderState state : states) {
            if (state instanceof ItemState) {
                ItemState itemState = (ItemState) state;
                itemState.setSlot(itemAtlas.getOrUpdate(itemState.getItem()));
            }
        }
    }

    private void preparePictureInPicture(List<DGRenderState> states) {
        boolean any = false;
        for (DGRenderState state : states) {
            if (state instanceof PictureInPictureState) any = true;
        }
        if (!any) return;

        RenderSystem.backupProjectionMatrix();
        try {
            for (DGRenderState state : states) {
                if (state instanceof PictureInPictureState) preparePictureInPicture((PictureInPictureState) state);
            }
        } finally {
            RenderSystem.restoreProjectionMatrix();
        }
    }

    private <T extends PictureInPictureRenderState> void preparePictureInPicture(PictureInPictureState state) {
        T pictureInPicture = (T) state.getPictureInPicture();
        PictureInPictureRenderer<T> renderer = (PictureInPictureRenderer<T>) nextPictureInPictureRenderer(pictureInPicture.getClass());
        if (renderer == null) return;

        GuiRenderState scratch = new GuiRenderState();
        renderer.prepare(pictureInPicture, scratch, Minecraft.getInstance().gameRenderer.featureRenderDispatcher(), textureScale(state.getPose()));
        scratch.forEachElement(element -> {
            if (element instanceof BlitRenderState) state.setBlit((BlitRenderState) element);
        }, GuiRenderState.TraverseRange.ALL);
    }

    private PictureInPictureRenderer<?> nextPictureInPictureRenderer(Class<?> stateClass) {
        Supplier<PictureInPictureRenderer<?>> factory = pictureInPictureFactories.get(stateClass);
        if (factory == null) return null;
        List<PictureInPictureRenderer<?>> renderers = pictureInPictureRenderers.computeIfAbsent(stateClass, c -> new ArrayList<>());
        int index = pictureInPictureUsed.merge(stateClass, 1, Integer::sum) - 1;
        if (index == renderers.size()) renderers.add(factory.get());
        return renderers.get(index);
    }

    private static int textureScale(Matrix3x2f pose) {
        double scale = Math.max(Math.hypot(pose.m00, pose.m01), Math.hypot(pose.m10, pose.m11));
        return Math.max(1, (int) Math.ceil(scale - 1.0E-3));
    }

    private void recordMesh(List<Step> steps, BufferBuilder bufferBuilder, RenderPipeline pipeline, TextureSetup textures, Rectangle scissor) {
        MeshData mesh = bufferBuilder.build();
        if (mesh != null)
            steps.add(new Step(mesh, pipeline, textures, scissor, null, 0, null, null, null));
    }

    private void upload(List<Step> steps) {
        Map<VertexFormat, Integer> requiredSizes = new HashMap<>();
        for (Step step : steps) {
            if (step.mesh == null) continue;
            MeshData.DrawState drawState = step.mesh.drawState();
            requiredSizes.merge(drawState.format(), drawState.vertexCount() * drawState.format().getVertexSize(), Integer::sum);
        }
        for (Map.Entry<VertexFormat, Integer> entry : requiredSizes.entrySet()) {
            MappableRingBuffer vertexBuffer = vertexBuffers.get(entry.getKey());
            if (vertexBuffer == null || vertexBuffer.size() < entry.getValue()) {
                if (vertexBuffer != null) vertexBuffer.close();
                VertexFormat format = entry.getKey();
                vertexBuffers.put(format, new MappableRingBuffer(() -> "Dungeons Guide gui vertex buffer for " + format, GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, entry.getValue()));
            }
        }

        Map<VertexFormat, Integer> offsets = new HashMap<>();
        for (Step step : steps) {
            if (step.mesh == null) continue;
            VertexFormat format = step.mesh.drawState().format();
            MappableRingBuffer vertexBuffer = vertexBuffers.get(format);
            int offset = offsets.getOrDefault(format, 0);
            ByteBuffer meshVertexBuffer = step.mesh.vertexBuffer();
            int size = meshVertexBuffer.remaining();
            try (GpuBufferSlice.MappedView mappedView = vertexBuffer.currentBuffer().slice(offset, size).map(false, true)) {
                MemoryUtil.memCopy(meshVertexBuffer, mappedView.data());
            }
            offsets.put(format, offset + size);
            step.baseVertex = offset / format.getVertexSize();
            step.vertexBuffer = vertexBuffer.currentBuffer();

            if (step.uniforms != null) {
                ShaderUniforms uniforms = step.uniforms;
                step.uniformSlice = shaderUniforms
                        .computeIfAbsent(uniforms.getClass(), c -> new DynamicUniformStorage<>("Dungeons Guide " + uniforms.blockName() + " UBO", uniforms.blockSize(), 16))
                        .writeUniform(uniforms);
            }
        }
    }

    private void draw(RenderPass renderPass, Step step) {
        MeshData.DrawState drawState = step.mesh.drawState();
        renderPass.setPipeline(step.pipeline);
        if (step.uniforms != null) renderPass.setUniform(step.uniforms.blockName(), step.uniformSlice);
        renderPass.setVertexBuffer(0, step.vertexBuffer.slice());
        if (step.scissor != null) {
            renderPass.enableScissor(step.scissor.x, step.scissor.y, step.scissor.width, step.scissor.height);
        } else {
            renderPass.disableScissor();
        }
        if (step.textures.texure0() != null) renderPass.bindTexture("Sampler0", step.textures.texure0(), step.textures.sampler0());
        if (step.textures.texure1() != null) renderPass.bindTexture("Sampler1", step.textures.texure1(), step.textures.sampler1());
        if (step.textures.texure2() != null) renderPass.bindTexture("Sampler2", step.textures.texure2(), step.textures.sampler2());

        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(drawState.primitiveTopology());
        renderPass.setIndexBuffer(indices.getBuffer(drawState.indexCount()), indices.type());
        renderPass.drawIndexed(drawState.indexCount(), 1, 0, step.baseVertex, 0);
    }

    private void applyStencil(StencilState state) {
        switch (state.getAction()) {
            case BEGIN_MASK:
                Rectangle scissor = state.scissor();
                if (scissor != null) {
                    GlStateManager._enableScissorTest();
                    GlStateManager._scissorBox(scissor.x, scissor.y, scissor.width, scissor.height);
                } else {
                    GlStateManager._disableScissorTest();
                }
                GL11.glEnable(GL11.GL_STENCIL_TEST);
                GL11.glClearStencil(0);
                GL11.glStencilMask(0xFF);
                GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);
                GL11.glStencilFunc(GL11.GL_ALWAYS, 1, 0xFF);
                GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_REPLACE, GL11.GL_REPLACE);
                break;
            case BEGIN_MASKED:
                GL11.glStencilFunc(GL11.GL_EQUAL, state.getRef(), 0xFF);
                GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
                break;
            case END:
                GL11.glDisable(GL11.GL_STENCIL_TEST);
                break;
        }
    }

    private RenderPipeline maskVariant(RenderPipeline base) {
        return maskPipelines.computeIfAbsent(base, pipeline -> {
            RenderPipeline.Builder builder = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/stencil_mask/" + pipeline.getLocation().getNamespace() + "/" + pipeline.getLocation().getPath()))
                    .withVertexShader(pipeline.getVertexShader())
                    .withFragmentShader(pipeline.getFragmentShader())
                    .withVertexBinding(0, pipeline.getVertexFormatBinding(0))
                    .withPrimitiveTopology(pipeline.getPrimitiveTopology())
                    .withCull(pipeline.isCull())
                    .withPolygonMode(pipeline.getPolygonMode())
                    .withDepthStencilState(Optional.ofNullable(pipeline.getDepthStencilState()))
                    .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_NONE));
            for (BindGroupLayout bindGroupLayout : pipeline.getBindGroupLayouts()) {
                builder.withBindGroupLayout(bindGroupLayout);
            }
            for (String flag : pipeline.getShaderDefines().flags()) {
                builder.withShaderDefine(flag);
            }
            for (Map.Entry<String, String> define : pipeline.getShaderDefines().values().entrySet()) {
                try {
                    builder.withShaderDefine(define.getKey(), Integer.parseInt(define.getValue()));
                } catch (NumberFormatException e) {
                    builder.withShaderDefine(define.getKey(), Float.parseFloat(define.getValue()));
                }
            }
            return builder.build();
        });
    }

    @Override
    public void close() {
        if (itemAtlas != null) itemAtlas.close();
        for (List<PictureInPictureRenderer<?>> renderers : pictureInPictureRenderers.values()) {
            for (PictureInPictureRenderer<?> renderer : renderers) {
                renderer.close();
            }
        }
        for (DynamicUniformStorage<ShaderUniforms> storage : shaderUniforms.values()) {
            storage.close();
        }
        byteBufferBuilder.close();
        projectionBuffer.close();
        for (MappableRingBuffer buffer : vertexBuffers.values()) {
            buffer.close();
        }
    }

    @AllArgsConstructor
    private static class Job {
        private final StencilImage target;
        private final List<DGRenderState> states;
    }

    @AllArgsConstructor
    private static class Step {
        private final MeshData mesh;
        private final RenderPipeline pipeline;
        private final TextureSetup textures;
        private final Rectangle scissor;
        private final StencilState stencil;
        private int baseVertex;
        private GpuBuffer vertexBuffer;
        private ShaderUniforms uniforms;
        private GpuBufferSlice uniformSlice;
    }
}
