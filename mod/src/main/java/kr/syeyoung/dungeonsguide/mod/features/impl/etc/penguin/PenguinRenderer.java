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
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

public class PenguinRenderer extends LivingEntityRenderer<Player, PenguinRenderState, PenguinModel> {
    private final Map<String, PenguinModel> models;
    private final PenguinHeldItemLayer heldItemLayer;
    private final PenguinCapeLayer capeLayer;

    public PenguinRenderer(EntityRendererProvider.Context context) {
        super(context, new PenguinModel(PenguinModel.createPenguinLayer().bakeRoot()), 0.5F);
        this.models = Map.of(
                "penguin", new PenguinModel(PenguinModel.createPenguinLayer().bakeRoot()),
                "crownpenguin", new PenguinModel(PenguinModel.createCrownPenguinLayer().bakeRoot())
        );
        this.heldItemLayer = new PenguinHeldItemLayer(this, context.getItemModelResolver());
        this.addLayer(heldItemLayer);
        this.capeLayer = new PenguinCapeLayer(this, context.getEquipmentAssets());
        this.addLayer(capeLayer);
    }

    @Override
    public PenguinRenderState createRenderState() {
        return new PenguinRenderState();
    }

    @Override
    public Identifier getTextureLocation(PenguinRenderState state) {
        return PenguinModel.TEXTURE;
    }

    @Override
    public void extractRenderState(Player entity, PenguinRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.crouching = entity.isCrouching();
        heldItemLayer.extractRenderState(entity, state);
    }

    public void extractFromAvatar(AvatarRenderState avatar, PenguinRenderState state) {
        capeLayer.extractRenderState(avatar, state);
    }

    @Override
    public void submit(PenguinRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        this.model = models.getOrDefault(state.modelName, models.get("penguin"));
        poseStack.pushPose();
        if (state.crouching) poseStack.translate(0.0, -0.203125 + 0.125, 0.0);
        super.submit(state, poseStack, submitNodeCollector, camera);
        poseStack.popPose();
    }
}
