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

package kr.syeyoung.dungeonsguide.mod.features.impl.etc.penguin;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class PenguinModel extends EntityModel<PenguinRenderState> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("dungeonsguide", "textures/penguin.png");
    public static final float SCALE = 1.5F;

    private final ModelPart penguin;
    private final ModelPart beakTip;

    public PenguinModel(ModelPart root) {
        super(root);
        this.penguin = root.getChild("penguin");
        this.beakTip = penguin.getChild("beak_tip");
    }

    public static LayerDefinition createPenguinLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition penguin = mesh.getRoot().addOrReplaceChild("penguin", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        penguin.addOrReplaceChild("body", CubeListBuilder.create().texOffs(62, 0).addBox(-3, -18, -3, 6, 16, 6), PartPose.ZERO);
        penguin.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(86, 0).addBox(-1, -16, -5, 2, 3, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("beak_tip", CubeListBuilder.create().texOffs(0, 22).addBox(-1, -1, -1, 2, 2, 2), PartPose.offset(0, -14, -6));
        penguin.addOrReplaceChild("left_crest", CubeListBuilder.create().texOffs(16, 22).addBox(1, -18, 3, 2, 2, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("right_crest", CubeListBuilder.create().texOffs(8, 22).addBox(-3, -18, 3, 2, 2, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("left_flipper", CubeListBuilder.create().texOffs(24, 22).addBox(3, -12, -1, 2, 8, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("right_flipper", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -12, -1, 2, 8, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(30, 0).addBox(1, -2, -5, 2, 2, 4), PartPose.ZERO);
        penguin.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(42, 0).addBox(-3, -2, -5, 2, 2, 4), PartPose.ZERO);
        penguin.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(8, 0).addBox(-1, -2, -1, 2, 2, 9), PartPose.ZERO);
        penguin.addOrReplaceChild("tail_base", CubeListBuilder.create().texOffs(54, 0).addBox(-1, -4, 3, 2, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 96, 32);
    }

    public static LayerDefinition createCrownPenguinLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition penguin = mesh.getRoot().addOrReplaceChild("penguin", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        penguin.addOrReplaceChild("body", CubeListBuilder.create().texOffs(62, 0).addBox(-3, -18, -3, 6, 16, 6), PartPose.ZERO);
        penguin.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(86, 0).addBox(-1, -16, -5, 2, 3, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("beak_tip", CubeListBuilder.create().texOffs(0, 22).addBox(-1, -1, -1, 2, 2, 2), PartPose.offset(0, -14, -6));
        penguin.addOrReplaceChild("left_crest", CubeListBuilder.create().texOffs(16, 22).addBox(1, -18, 3, 2, 2, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("right_crest", CubeListBuilder.create().texOffs(8, 22).addBox(-3, -18, 3, 2, 2, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("left_flipper", CubeListBuilder.create().texOffs(24, 22).addBox(3, -12, -1, 2, 8, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("right_flipper", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -12, -1, 2, 8, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(30, 0).addBox(1, -2, -5, 2, 2, 4), PartPose.ZERO);
        penguin.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(42, 0).addBox(-3, -2, -5, 2, 2, 4), PartPose.ZERO);
        penguin.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(8, 0).addBox(-1, -2, -1, 2, 2, 9), PartPose.ZERO);
        penguin.addOrReplaceChild("tail_base", CubeListBuilder.create().texOffs(54, 0).addBox(-1, -4, 3, 2, 2, 2), PartPose.ZERO);
        penguin.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(32, 22).addBox(-2, -20, -2, 4, 2, 0)
                .texOffs(40, 22).addBox(-2, -20, 2, 4, 2, 0)
                .texOffs(48, 22).addBox(-2, -20, -2, 0, 2, 4)
                .texOffs(56, 22).addBox(2, -20, -2, 0, 2, 4), PartPose.ZERO);
        return LayerDefinition.create(mesh, 96, 32);
    }

    public ModelPart getPenguin() {
        return penguin;
    }

    public ModelPart getBeakTip() {
        return beakTip;
    }

    @Override
    public void setupAnim(PenguinRenderState state) {
        super.setupAnim(state);
        penguin.yRot = state.yRot * Mth.DEG_TO_RAD;
        penguin.xScale = SCALE;
        penguin.yScale = SCALE;
        penguin.zScale = SCALE;
    }
}
