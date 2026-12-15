/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2023  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.render.shader;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class ShaderManager {
    private static final Map<String, ShaderProgram> shaders = new HashMap<>();

    static {
        register("shaders/roundrect", Identifier.withDefaultNamespace("core/gui"), "RoundRect");
        register("shaders/chromaroundrect", Identifier.fromNamespaceAndPath("dungeonsguide", "chromaroundrect"), "RoundRect");
        register("shaders/chromacircle", Identifier.withDefaultNamespace("core/gui"), "ChromaCircle");
        register("shaders/donut", Identifier.withDefaultNamespace("core/gui"), "Donut");
        register("shaders/etherwarppreview", Identifier.withDefaultNamespace("core/gui"), "EtherwarpPreview");
    }

    private static void register(String name, Identifier vertexShader, String uniformBlock) {
        String shaderName = name.substring("shaders/".length());
        RenderPipeline pipeline = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
                .withLocation(Identifier.fromNamespaceAndPath("dungeonsguide", "pipeline/" + shaderName))
                .withVertexShader(vertexShader)
                .withFragmentShader(Identifier.fromNamespaceAndPath("dungeonsguide", shaderName))
                .withBindGroupLayout(BindGroupLayout.builder().withUniform(uniformBlock, UniformType.UNIFORM_BUFFER).build())
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        shaders.put(name, new ShaderProgram(name, pipeline));
    }

    public static void onResourceReload() {
        RenderSystem.getDevice().clearPipelineCache();
    }

    public static ShaderProgram getShader(String str) {
        return shaders.get(str);
    }
}
