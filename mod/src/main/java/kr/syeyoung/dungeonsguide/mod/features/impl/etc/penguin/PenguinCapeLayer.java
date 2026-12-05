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
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.equipment.Equippable;

public class PenguinCapeLayer extends RenderLayer<PenguinRenderState, PenguinModel> {
    private final PenguinCapeModel model;
    private final EquipmentAssetManager equipmentAssets;

    public PenguinCapeLayer(RenderLayerParent<PenguinRenderState, PenguinModel> renderer, EquipmentAssetManager equipmentAssets) {
        super(renderer);
        this.model = new PenguinCapeModel(PenguinCapeModel.createLayer().bakeRoot());
        this.equipmentAssets = equipmentAssets;
    }

    public void extractRenderState(AvatarRenderState avatar, PenguinRenderState state) {
        state.capeTexture = null;
        if (avatar.isInvisible || !avatar.showCape || avatar.skin.cape() == null) return;
        Equippable equippable = avatar.chestEquipment.get(DataComponents.EQUIPPABLE);
        EquipmentClientInfo equipment = equippable != null && equippable.assetId().isPresent() ? equipmentAssets.get(equippable.assetId().get()) : null;
        if (equipment != null && !equipment.getLayers(EquipmentClientInfo.LayerType.WINGS).isEmpty()) return;
        state.capeTexture = avatar.skin.cape().texturePath();
        state.capeOverArmor = equipment != null && !equipment.getLayers(EquipmentClientInfo.LayerType.HUMANOID).isEmpty();
        state.capeFlap = avatar.capeFlap;
        state.capeLean = avatar.capeLean;
        state.capeLean2 = avatar.capeLean2;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, PenguinRenderState state, float yRot, float xRot) {
        if (state.capeTexture == null) return;

        poseStack.pushPose();
        getParentModel().getPenguin().translateAndRotate(poseStack);
        if (state.capeOverArmor) poseStack.translate(0.0F, -0.053125F, 0.06875F);
        submitNodeCollector.submitModel(model, state, poseStack, RenderTypes.entitySolid(state.capeTexture), lightCoords, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null);
        poseStack.popPose();
    }
}
