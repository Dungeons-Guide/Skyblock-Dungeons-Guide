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

import kr.syeyoung.dungeonsguide.mod.render.world.CompiledBlockMesh;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class BlockGhostFeatureRenderer implements FeatureRenderer<BlockGhostFeatureRenderer.Submit> {
    public static final FeatureRendererType<Submit> TYPE = FeatureRendererType.create("dungeonsguide:block_ghost");

    private final List<List<CompiledBlockMesh.Draw>> groups = new ArrayList<>();

    @Override
    public void prepareGroup(FeatureFrameContext context, List<Submit> submits, boolean strictlyOrdered) {
        List<CompiledBlockMesh.Draw> draws = new ArrayList<>();
        for (Submit submit : submits) draws.addAll(submit.mesh().prepare(submit.offset()));
        groups.add(draws);
    }

    @Override
    public void executeGroup(FeatureFrameContext context, int groupIndex, List<Submit> submits, boolean strictlyOrdered) {
        for (CompiledBlockMesh.Draw draw : groups.get(groupIndex)) draw.execute();
    }

    @Override
    public void finishExecute(FeatureFrameContext context) {
        groups.clear();
    }

    public record Submit(CompiledBlockMesh mesh, Vector3f offset) implements SubmitNode {
        @Override
        public FeatureRendererType<Submit> featureType() {
            return TYPE;
        }
    }
}
