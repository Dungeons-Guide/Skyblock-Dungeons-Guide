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

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kr.syeyoung.dungeonsguide.launcher.FabricEventBridge;
import kr.syeyoung.dungeonsguide.mod.events.impl.ScreenOpenEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.WorldUnloadEvent;
import kr.syeyoung.dungeonsguide.mod.fakeserver.DungeonIntegratedServer;
import kr.syeyoung.dungeonsguide.mod.fakeserver.DungeonRoomChunkGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.Services;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void dungeonsguide$onSetScreen(Screen _screen, CallbackInfo ci, @Local(argsOnly = true) LocalRef<Screen> screen) {
        ScreenOpenEvent event = new ScreenOpenEvent(screen.get());
        if (FabricEventBridge.fire(event)) {
            ci.cancel();
            return;
        }
        screen.set(event.gui);
    }

    @Inject(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", at = @At("HEAD"))
    private void dungeonsguide$onLevelChange(ClientLevel level, boolean stopSound, CallbackInfo ci) {
        ClientLevel previous = ((Minecraft) (Object) this).level;
        if (previous != null)
            FabricEventBridge.fire(new WorldUnloadEvent(previous));
    }

    @WrapOperation(method = "lambda$doWorldLoad$0", at = @At(value = "NEW", target = "net/minecraft/client/server/IntegratedServer"))
    private IntegratedServer dungeonsguide$createDungeonIntegratedServer(Thread serverThread, Minecraft minecraft, LevelStorageSource.LevelStorageAccess levelStorageAccess, PackRepository packRepository, WorldStem worldStem, Optional<GameRules> gameRules, Services services, LevelLoadListener levelLoadListener, Operation<IntegratedServer> original) {
        if (!(worldStem.worldDataAndGenSettings().genSettings().dimensions().get(LevelStem.OVERWORLD).map(LevelStem::generator).orElse(null) instanceof DungeonRoomChunkGenerator))
            return original.call(serverThread, minecraft, levelStorageAccess, packRepository, worldStem, gameRules, services, levelLoadListener);
        return new DungeonIntegratedServer(serverThread, minecraft, levelStorageAccess, packRepository, worldStem, gameRules, services, levelLoadListener);
    }
}
