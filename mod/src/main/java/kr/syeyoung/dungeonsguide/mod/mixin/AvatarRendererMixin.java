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

package kr.syeyoung.dungeonsguide.mod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import kr.syeyoung.dungeonsguide.mod.events.FabricEventBridge;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderPlayerEvent;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin extends LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel> {
    private AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("RETURN"))
    private void dungeonsguide$extractRenderState(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        FabricEventBridge.fire(new RenderPlayerEvent.Extract(avatar, state, partialTicks));
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void submit(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        EntityRenderer renderer = state.getData(RenderPlayerEvent.Extract.REPLACEMENT_RENDERER);
        EntityRenderState replacementState = state.getData(RenderPlayerEvent.Extract.REPLACEMENT_STATE);
        if (renderer == null || replacementState == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        replacementState.outlineColor = state.outlineColor;
        if (replacementState instanceof LivingEntityRenderState living) {
            living.bodyRot = state.bodyRot;
            living.yRot = state.yRot;
            living.xRot = state.xRot;
            living.scale = state.scale;
            living.boundingBoxWidth = state.boundingBoxWidth;
            living.boundingBoxHeight = state.boundingBoxHeight;
        }
        renderer.submit(replacementState, poseStack, submitNodeCollector, camera);
    }
}
