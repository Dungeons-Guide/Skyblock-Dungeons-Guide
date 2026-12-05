/*
 *     Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 *     Copyright (C) 2026  cyoung06 (syeyoung)
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as published
 *     by the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.mod.fakeserver;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Services;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.apache.commons.io.FileUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

public class DungeonIntegratedServer extends IntegratedServer {
    public DungeonIntegratedServer(Thread serverThread, Minecraft minecraft, LevelStorageSource.LevelStorageAccess levelStorageAccess, PackRepository packRepository, WorldStem worldStem, Optional<GameRules> gameRules, Services services, LevelLoadListener levelLoadListener) {
        super(serverThread, minecraft, levelStorageAccess, packRepository, worldStem, gameRules, services, levelLoadListener);
    }

    @Override
    protected boolean initServer() {
        if (!super.initServer()) return false;
        getGameRules().set(GameRules.SPAWN_MOBS, false, this);
        getGameRules().set(GameRules.ADVANCE_TIME, false, this);
        getGameRules().set(GameRules.RANDOM_TICK_SPEED, 0, this);
        ServerLevel overworld = overworld();
        overworld.setRespawnData(LevelData.RespawnData.of(overworld.dimension(), new BlockPos(0, 120, 0), 0.0F, 0.0F));
        return true;
    }

    public void onPlayerJoin(ServerPlayer player) {
        player.teleportTo(0, 70, 0);
        player.getInventory().setItem(0, new ItemStack(Items.STICK));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION));
    }

    @Override
    public void stopServer() {
        Path worldDirectory = getWorldPath(LevelResource.ROOT);
        super.stopServer();
        try {
            FileUtils.deleteDirectory(worldDirectory.toFile());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
