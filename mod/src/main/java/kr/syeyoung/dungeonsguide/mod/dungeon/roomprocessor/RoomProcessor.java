/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2021  cyoung06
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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor;

import kr.syeyoung.dungeonsguide.mod.events.impl.RenderHUDEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingTickEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingDeathEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ScreenRenderEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.BlockUpdateEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.KeyBindPressedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.PlayerInteractEntityEvent;
import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.events.impl.PlayerInteractEvent;
import net.minecraft.world.level.chunk.LevelChunk;

public interface RoomProcessor {
    void tick();
    void drawScreen(RenderHUDEvent event);
    void drawWorld(RenderWorldEvent event);
    void chatReceived(Component chat);
    void actionbarReceived(Component chat);

    boolean readGlobalChat();

    void onPostGuiRender(ScreenRenderEvent.Post event);
    void onEntityUpdate(LivingTickEvent updateEvent);
    void onEntityDeath(LivingDeathEvent deathEvent);

    void onKeybindPress(KeyBindPressedEvent keyInputEvent);

    void onInteract(PlayerInteractEntityEvent event);
    void onInteractBlock(PlayerInteractEvent event);

    void onBlockUpdate(BlockUpdateEvent blockUpdateEvent);

    void chunkUpdate(LevelChunk oldChunk, LevelChunk newChunk);
}