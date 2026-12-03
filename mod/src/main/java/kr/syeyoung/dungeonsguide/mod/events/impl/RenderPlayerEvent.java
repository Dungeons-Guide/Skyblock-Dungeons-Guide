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

package kr.syeyoung.dungeonsguide.mod.events.impl;

import kr.syeyoung.dungeonsguide.mod.events.DGEvent;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Avatar;

public abstract class RenderPlayerEvent {
    public static class Extract extends DGEvent {
        public static final RenderStateDataKey<EntityRenderer<?, ?>> REPLACEMENT_RENDERER = RenderStateDataKey.create(() -> "dungeonsguide:replacement_renderer");
        public static final RenderStateDataKey<EntityRenderState> REPLACEMENT_STATE = RenderStateDataKey.create(() -> "dungeonsguide:replacement_state");

        public final Avatar avatar;
        public final AvatarRenderState state;
        public final float partialTicks;

        public Extract(Avatar avatar, AvatarRenderState state, float partialTicks) {
            this.avatar = avatar;
            this.state = state;
            this.partialTicks = partialTicks;
        }

        public <S extends EntityRenderState> void replace(EntityRenderer<?, S> renderer, S replacementState) {
            state.setData(REPLACEMENT_RENDERER, renderer);
            state.setData(REPLACEMENT_STATE, replacementState);
        }
    }
}
