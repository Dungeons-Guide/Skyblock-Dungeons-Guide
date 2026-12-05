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

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class DGRenderTypes {
    private static final DepthStencilState NO_DEPTH = new DepthStencilState(CompareOp.ALWAYS_PASS, false);

    private static final RenderPipeline FILLED_SEE_THROUGH_PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/filled_see_through"))
            .withCull(false)
            .withDepthStencilState(NO_DEPTH)
            .build();
    private static final RenderPipeline FILLED_DEPTH_TESTED_PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/filled_depth_tested"))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false, 1.0F, 1.0F))
            .build();
    private static final RenderPipeline LINES_SEE_THROUGH_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/lines_see_through"))
            .withDepthStencilState(NO_DEPTH)
            .build();
    private static final RenderPipeline BEACON_BEAM_SEE_THROUGH_PIPELINE = RenderPipeline.builder(RenderPipelines.BEACON_BEAM_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/beacon_beam_see_through"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(NO_DEPTH)
            .build();

    private static final RenderType FILLED_SEE_THROUGH = RenderType.create("dungeonsguide_filled_see_through",
            RenderSetup.builder(FILLED_SEE_THROUGH_PIPELINE).sortOnUpload().createRenderSetup());
    private static final RenderType FILLED_DEPTH_TESTED = RenderType.create("dungeonsguide_filled_depth_tested",
            RenderSetup.builder(FILLED_DEPTH_TESTED_PIPELINE).sortOnUpload().createRenderSetup());
    private static final RenderType LINES_SEE_THROUGH = RenderType.create("dungeonsguide_lines_see_through",
            RenderSetup.builder(LINES_SEE_THROUGH_PIPELINE).createRenderSetup());
    private static final RenderType BEACON_BEAM_SEE_THROUGH = RenderType.create("dungeonsguide_beacon_beam_see_through",
            RenderSetup.builder(BEACON_BEAM_SEE_THROUGH_PIPELINE).withTexture("Sampler0", BeaconRenderer.BEAM_LOCATION).sortOnUpload().createRenderSetup());

    private static final RenderPipeline IMAGE_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/image"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();
    private static final RenderPipeline IMAGE_SEE_THROUGH_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/image_see_through"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
            .withCull(false)
            .withDepthStencilState(NO_DEPTH)
            .build();
    private static final RenderPipeline TEXTURED_QUAD_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/textured_quad"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();
    private static final RenderPipeline TEXTURED_QUAD_SEE_THROUGH_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/textured_quad_see_through"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withDepthStencilState(NO_DEPTH)
            .build();
    private static final VertexFormat REPEAT_FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("UV0", GpuFormat.RG32_FLOAT)
            .addAttribute("Color", GpuFormat.RGBA8_UNORM)
            .addAttribute("UV1", GpuFormat.RG16_SINT)
            .addAttribute("UV2", GpuFormat.RG16_SINT)
            .build();
    private static final RenderPipeline REPEAT_PIPELINE = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/repeat"))
            .withVertexShader(Identifier.fromNamespaceAndPath("dungeonsguide", "repeat"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("dungeonsguide", "repeat"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, REPEAT_FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();
    private static final RenderPipeline REPEAT_SEE_THROUGH_PIPELINE = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/repeat_see_through"))
            .withVertexShader(Identifier.fromNamespaceAndPath("dungeonsguide", "repeat"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("dungeonsguide", "repeat"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, REPEAT_FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(NO_DEPTH)
            .build();
    private static final DepthStencilState HIGHLIGHT_DEPTH_TESTED = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false, 1.0F, 10.0F);
    private static final DepthStencilState HIGHLIGHT_DEPTH_WRITE = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true);
    private static final DepthStencilState HIGHLIGHT_DEPTH_EQUAL = new DepthStencilState(CompareOp.EQUAL, false);
    private static final ColorTargetState NO_COLOR = new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_NONE);

    private static RenderPipeline blockHighlightPipeline(String name, ColorTargetState color, DepthStencilState depth) {
        return RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
                .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath("dungeonsguide", "highlight"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("dungeonsguide", "highlight"))
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withColorTargetState(color)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(depth)
                .build();
    }

    private static RenderPipeline modelHighlightPipeline(String name, ColorTargetState color, DepthStencilState depth) {
        return RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/" + name))
                .withColorTargetState(color)
                .withDepthStencilState(depth)
                .build();
    }

    private static RenderType blockHighlightType(String name, ColorTargetState color, DepthStencilState depth) {
        return RenderType.create("dungeonsguide_" + name,
                RenderSetup.builder(blockHighlightPipeline(name, color, depth)).withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS).createRenderSetup());
    }

    private static RenderType modelHighlightType(String name, ColorTargetState color, DepthStencilState depth) {
        return RenderType.create("dungeonsguide_" + name, RenderSetup.builder(modelHighlightPipeline(name, color, depth)).createRenderSetup());
    }

    private static final RenderType BLOCK_HIGHLIGHT = blockHighlightType("block_highlight", new ColorTargetState(BlendFunction.TRANSLUCENT), HIGHLIGHT_DEPTH_TESTED);
    private static final RenderType MODEL_HIGHLIGHT = modelHighlightType("model_highlight", new ColorTargetState(BlendFunction.TRANSLUCENT), HIGHLIGHT_DEPTH_TESTED);
    private static final RenderType BLOCK_HIGHLIGHT_DEPTH = blockHighlightType("block_highlight_depth", NO_COLOR, HIGHLIGHT_DEPTH_WRITE);
    private static final RenderType MODEL_HIGHLIGHT_DEPTH = modelHighlightType("model_highlight_depth", NO_COLOR, HIGHLIGHT_DEPTH_WRITE);
    private static final RenderType BLOCK_HIGHLIGHT_SEE_THROUGH = blockHighlightType("block_highlight_see_through", new ColorTargetState(BlendFunction.TRANSLUCENT), HIGHLIGHT_DEPTH_EQUAL);
    private static final RenderType MODEL_HIGHLIGHT_SEE_THROUGH = modelHighlightType("model_highlight_see_through", new ColorTargetState(BlendFunction.TRANSLUCENT), HIGHLIGHT_DEPTH_EQUAL);

    private static final VertexFormat DISTANT_BOX_FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("Color", GpuFormat.RGBA8_UNORM)
            .addAttribute("UV1", GpuFormat.RG16_SINT)
            .addAttribute("UV2", GpuFormat.RG16_SINT)
            .build();
    private static final RenderPipeline DISTANT_BOX_SEE_THROUGH_PIPELINE = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/distant_box_see_through"))
            .withVertexShader(Identifier.fromNamespaceAndPath("dungeonsguide", "distant_box"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("dungeonsguide", "distant_box"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DISTANT_BOX_FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(NO_DEPTH)
            .build();
    private static final RenderType DISTANT_BOX_SEE_THROUGH = RenderType.create("dungeonsguide_distant_box_see_through",
            RenderSetup.builder(DISTANT_BOX_SEE_THROUGH_PIPELINE).createRenderSetup());

    private static final RenderPipeline ENTITY_HIGHLIGHT_PIPELINE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/entity_highlight"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("dungeonsguide", "entity_highlight"))
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("NO_OVERLAY")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final Map<Identifier, RenderType> IMAGE = new HashMap<>();
    private static final Map<Identifier, RenderType> ENTITY_HIGHLIGHT = new HashMap<>();
    private static final Map<Identifier, RenderType> IMAGE_SEE_THROUGH = new HashMap<>();
    private static final Map<Identifier, RenderType> TEXTURED_QUAD = new HashMap<>();
    private static final Map<Identifier, RenderType> TEXTURED_QUAD_SEE_THROUGH = new HashMap<>();
    private static final Map<Identifier, RenderType> REPEAT = new HashMap<>();
    private static final Map<Identifier, RenderType> REPEAT_SEE_THROUGH = new HashMap<>();

    public static RenderType entityHighlight(Identifier texture) {
        return ENTITY_HIGHLIGHT.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_entity_highlight",
                RenderSetup.builder(ENTITY_HIGHLIGHT_PIPELINE).withTexture("Sampler0", t).useLightmap().sortOnUpload().createRenderSetup()));
    }

    public static RenderType filledSeeThrough() {
        return FILLED_SEE_THROUGH;
    }

    public static RenderType filledDepthTested() {
        return FILLED_DEPTH_TESTED;
    }

    public static RenderType linesSeeThrough() {
        return LINES_SEE_THROUGH;
    }

    public static RenderType beaconBeamSeeThrough() {
        return BEACON_BEAM_SEE_THROUGH;
    }

    public static RenderType image(Identifier texture) {
        return IMAGE.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_image",
                RenderSetup.builder(IMAGE_PIPELINE).withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    public static RenderType imageSeeThrough(Identifier texture) {
        return IMAGE_SEE_THROUGH.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_image_see_through",
                RenderSetup.builder(IMAGE_SEE_THROUGH_PIPELINE).withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    public static RenderType texturedQuad(Identifier texture) {
        return TEXTURED_QUAD.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_textured_quad",
                RenderSetup.builder(TEXTURED_QUAD_PIPELINE).withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    public static RenderType texturedQuadSeeThrough(Identifier texture) {
        return TEXTURED_QUAD_SEE_THROUGH.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_textured_quad_see_through",
                RenderSetup.builder(TEXTURED_QUAD_SEE_THROUGH_PIPELINE).withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    public static RenderType repeat(Identifier texture) {
        return REPEAT.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_repeat",
                RenderSetup.builder(REPEAT_PIPELINE).withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    public static RenderType repeatSeeThrough(Identifier texture) {
        return REPEAT_SEE_THROUGH.computeIfAbsent(texture, t -> RenderType.create("dungeonsguide_repeat_see_through",
                RenderSetup.builder(REPEAT_SEE_THROUGH_PIPELINE).withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    public static RenderType distantBoxSeeThrough() {
        return DISTANT_BOX_SEE_THROUGH;
    }

    public static RenderType blockHighlight() {
        return BLOCK_HIGHLIGHT;
    }

    public static RenderType modelHighlight() {
        return MODEL_HIGHLIGHT;
    }

    public static RenderType blockHighlightDepth() {
        return BLOCK_HIGHLIGHT_DEPTH;
    }

    public static RenderType modelHighlightDepth() {
        return MODEL_HIGHLIGHT_DEPTH;
    }

    public static RenderType blockHighlightSeeThrough() {
        return BLOCK_HIGHLIGHT_SEE_THROUGH;
    }

    public static RenderType modelHighlightSeeThrough() {
        return MODEL_HIGHLIGHT_SEE_THROUGH;
    }
}
