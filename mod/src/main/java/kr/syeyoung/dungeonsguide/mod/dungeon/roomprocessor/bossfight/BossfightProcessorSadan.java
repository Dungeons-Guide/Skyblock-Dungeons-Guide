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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.bossfight;

import kr.syeyoung.dungeonsguide.mod.utils.string.ComponentMatcher;
import kr.syeyoung.dungeonsguide.mod.events.impl.LivingTickEvent;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.animal.golem.IronGolem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BossfightProcessorSadan extends GeneralBossfightProcessor {
    public BossfightProcessorSadan() {
        super("CATACOMBS_FLOOR_SIX");
        addPhase(PhaseData.builder()
                .phase("start")
                // "So you made it all the way §r§fhere...and§r§f you wish to defy me? Sadan?!§r"
                .signatureMsg("So you made it all the way here...and you wish to defy me? Sadan?!")
                .nextPhase("fight-1").build()
        );
        addPhase(PhaseData.builder()
                .phase("fight-1")
                // "§r§c[BOSS] Sadan §r§f: I am the bridge between this realm and the world below! You shall not pass!§r"
                .signatureMsg("[BOSS] Sadan : I am the bridge between this realm and the world below! You shall not pass!")
                .nextPhase("first-defeat").build()
        );
        addPhase(PhaseData.builder()
                .phase("first-defeat")
                // "§r§c[BOSS] Sadan §r§f: ENOUGH!§r"
                .signatureMsg("[BOSS] Sadan : ENOUGH!")
                .nextPhase("fight-2").build()
        );
        addPhase(PhaseData.builder()
                .phase("fight-2")
                // "§r§c[BOSS] Sadan §r§f: My giants! Unleashed!§r"
                .signatureMsg("[BOSS] Sadan : My giants! Unleashed!")
                .nextPhase("second-defeat").build()
        );
        addPhase(PhaseData.builder()
                .phase("second-defeat")
                // "§r§c[BOSS] Sadan §r§f: You did it. I understand now, you have earned my respect.§r"
                .signatureMsg("[BOSS] Sadan : You did it. I understand now, you have earned my respect.")
                .nextPhase("fight-3").build()
        );
        addPhase(PhaseData.builder()
                .phase("fight-3")
                // "§r§c[BOSS] Sadan §r§f: I'm sorry but I need to concentrate. I wish it didn't have to come to this.§r"
                .signatureMsg("[BOSS] Sadan : I'm sorry but I need to concentrate. I wish it didn't have to come to this.")
                .nextPhase("final-defeat").build()
        );
        addPhase(PhaseData.builder()
                .phase("final-defeat")
                // "§r§c[BOSS] Sadan §r§f: NOOOOOOOOO!!! THIS IS IMPOSSIBLE!!§r"
                .signatureMsg("[BOSS] Sadan : NOOOOOOOOO!!! THIS IS IMPOSSIBLE!!").build()
        );
    }

    @Override
    public List<HealthData> getHealths() {
        List<HealthData> healths = new ArrayList<HealthData>();
        {
            long health = 0;
            if (sadanStand != null) {
                String healthPart = TextUtils.getVisibleText(sadanStand.getName()).split(" ")[2];
                health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
            }
            healths.add(new HealthData("Sadan", (int) health, 40000000, this.getCurrentPhase().equals("fight-3")));
        }
        if (getCurrentPhase().equals("fight-2")) {
            {
                long health = 0;
                if (diamondGiant != null) {
                    String healthPart = TextUtils.getVisibleText(diamondGiant.getName()).split(" ")[4];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("The Diamond Giant", (int) health, 25000000, this.getCurrentPhase().equals("fight-2")));
            }
            {
                long health = 0;
                if (bigfootGiant != null) {
                    String healthPart = TextUtils.getVisibleText(bigfootGiant.getName()).split(" ")[2];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("Bigfoot", (int) health, 25000000, this.getCurrentPhase().equals("fight-2")));
            }
            {
                long health = 0;
                if (laserGiant != null) {
                    String healthPart = TextUtils.getVisibleText(laserGiant.getName()).split(" ")[2];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("L.A.S.R.", (int) health, 25000000, this.getCurrentPhase().equals("fight-2")));
            }
            {
                long health = 0;
                if (boulderGiant != null) {
                    String healthPart = TextUtils.getVisibleText(boulderGiant.getName()).split(" ")[4];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("Jolly Pink Giant", (int) health, 25000000, this.getCurrentPhase().equals("fight-2")));
            }
        }
        return healths;
    }

    @Override
    public String getBossName() {
        return "Sadan";
    }

    private ArmorStand sadanStand;
    private ArmorStand diamondGiant;
    private ArmorStand laserGiant;
    private ArmorStand bigfootGiant;
    private ArmorStand boulderGiant;
    private static final ComponentMatcher SADAN_STAND = ComponentMatcher.compile("§5\uE073 §cSadan");
    private static final ComponentMatcher JOLLY_PINK_GIANT = ComponentMatcher.compile("§[dl]Jolly Pink Giant");
    private static final ComponentMatcher LASR = ComponentMatcher.compile("§[4l]L\\.A\\.S\\.R\\.");
    private static final ComponentMatcher DIAMOND_GIANT = ComponentMatcher.compile("§[3l]The Diamond Giant");
    private static final ComponentMatcher BIGFOOT = ComponentMatcher.compile("§[cl]Bigfoot");

    private static final ComponentMatcher TERRACOTTA = ComponentMatcher.compile("^Terracotta $");
    private static final ComponentMatcher SADAN = ComponentMatcher.compile("^Sadan $");
    @Override
    public void onEntityUpdate(LivingTickEvent updateEvent) {
        if (updateEvent.entityLiving instanceof ArmorStand) {
            if (SADAN_STAND.matches(updateEvent.entityLiving.getName()))
                sadanStand = (ArmorStand) updateEvent.entityLiving;
            else if (JOLLY_PINK_GIANT.matches(updateEvent.entityLiving.getName()))
                boulderGiant = (ArmorStand) updateEvent.entityLiving;
            else if (LASR.matches(updateEvent.entityLiving.getName()))
                laserGiant = (ArmorStand) updateEvent.entityLiving;
            else if (DIAMOND_GIANT.matches(updateEvent.entityLiving.getName()))
                diamondGiant = (ArmorStand) updateEvent.entityLiving;
            else if (BIGFOOT.matches(updateEvent.entityLiving.getName()))
                bigfootGiant = (ArmorStand) updateEvent.entityLiving;
        } else if (updateEvent.entityLiving instanceof Giant) {

            if (updateEvent.entityLiving.getY() < 55) {
                mapping.put(updateEvent.entityLiving.getId(), 50);
            } else if (Math.abs(updateEvent.entityLiving.getY() - 84.0) < 0.01) {
                boolean xS = Math.abs(updateEvent.entityLiving.getX() - -16.5) < 0.01;
                boolean xB = Math.abs(updateEvent.entityLiving.getX() - -0.5) < 0.01;
                boolean zS = Math.abs(updateEvent.entityLiving.getZ() - 53.5) < 0.01;
                boolean zB = Math.abs(updateEvent.entityLiving.getZ() - 79.5) < 0.01;

                // 43 44 51 52
                if (xS && zS) {
                    mapping.put(updateEvent.entityLiving.getId(), 52); // jolley
                } else if (xS && zB) {
                    mapping.put(updateEvent.entityLiving.getId(), 43); // diamond
                } else if (xB && zB) {
                    mapping.put(updateEvent.entityLiving.getId(), 51); // big foot
                } else if (xB && zS) {
                    mapping.put(updateEvent.entityLiving.getId(), 49); // laser
                }
            }
            // lpx
            // fpx

            // -8.5 66.5 54.0
            // -16.5 79.5
            // -0.5 53.5
            // -0.5 79.5
            // -16.5 53.5
        }
    }

    private Map<Integer, Integer> mapping = new HashMap<>();


    @Override
    public MarkerData convertToMarker(Entity entity) {
        if (entity instanceof IronGolem) {
            return MarkerData.fromEntity(entity, MarkerData.MobType.GOLEM, Math.abs(entity.getXRot() - 59.0625) < 0.01 ? 42 : 49);
        } else if (entity instanceof Giant) {
            Integer map = mapping.get(entity.getId());
            if (map == null) return null;
            return MarkerData.fromEntity(entity, MarkerData.MobType.MINIBOSS, map);
        } else if (entity instanceof RemotePlayer) {
            if (TERRACOTTA.matches(entity.getName())) {
                return MarkerData.fromEntity(entity, MarkerData.MobType.TERRACOTA, 41);
            } else if (SADAN.matches(entity.getName())) {
                return MarkerData.fromEntity(entity, MarkerData.MobType.TERRACOTA, 40);
            }
        }
        return null;
    }
}