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

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class PenguinHeldItemLayer extends RenderLayer<PenguinRenderState, PenguinModel> {
    private final ItemModelResolver itemModelResolver;

    public PenguinHeldItemLayer(RenderLayerParent<PenguinRenderState, PenguinModel> renderer, ItemModelResolver itemModelResolver) {
        super(renderer);
        this.itemModelResolver = itemModelResolver;
    }

    public void extractRenderState(Player player, PenguinRenderState state) {
        ItemStack heldItem = player.getMainHandItem();
        itemModelResolver.updateForLiving(state.heldItem, heldItem, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, player);
        boolean bow = heldItem.is(Items.BOW);
        boolean onEdge = false;
        if (state.heldItem.activeLayerCount > 0) {
            Vector3fc rotation = state.heldItem.layers[0].itemTransform.rotation();
            Vector3f faceNormal = new Vector3f(0, 0, 1)
                    .rotate(new Quaternionf().rotationXYZ(rotation.x() * Mth.DEG_TO_RAD, rotation.y() * Mth.DEG_TO_RAD, rotation.z() * Mth.DEG_TO_RAD))
                    .rotate(new Quaternionf().rotationXYZ(-90 * Mth.DEG_TO_RAD, 180 * Mth.DEG_TO_RAD, 0));
            onEdge = Math.abs(faceNormal.y()) < 0.5F;
        }
        Matrix4f pose = state.heldItemPose.identity();
        if (!bow && state.heldItem.usesBlockLight() && state.heldItem.activeLayerCount > 0) {
            ItemTransform transform = state.heldItem.layers[0].itemTransform;
            Vector3fc rotation = transform.rotation();
            pose.translate(0, 0.1F, -0.1F)
                    .rotateY(45 * Mth.DEG_TO_RAD)
                    .scale(0.2F)
                    .scale(1 / transform.scale().x(), 1 / transform.scale().y(), 1 / transform.scale().z())
                    .rotate(new Quaternionf().rotationXYZ(rotation.x() * Mth.DEG_TO_RAD, rotation.y() * Mth.DEG_TO_RAD, rotation.z() * Mth.DEG_TO_RAD).invert())
                    .translate(-transform.translation().x(), -transform.translation().y(), -transform.translation().z());
            return;
        }
        if (bow) pose.translate(0.0485F, -0.0372F, -0.172F);
        else if (onEdge) pose.translate(-0.0445F, 0, -0.0245F);
        else pose.translate(0, 0.0333F, -0.0173F);
        pose.scale(0.8F / PenguinModel.SCALE);
        if (bow) pose.rotateY(-90 * Mth.DEG_TO_RAD);
        if (onEdge) pose.rotateZ(90 * Mth.DEG_TO_RAD);
        pose.rotateX(-90 * Mth.DEG_TO_RAD).rotateY(180 * Mth.DEG_TO_RAD);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, PenguinRenderState state, float yRot, float xRot) {
        if (state.heldItem.isEmpty()) return;

        poseStack.pushPose();
        getParentModel().getPenguin().translateAndRotate(poseStack);
        getParentModel().getBeakTip().translateAndRotate(poseStack);
        poseStack.mulPose(state.heldItemPose);
        state.heldItem.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
