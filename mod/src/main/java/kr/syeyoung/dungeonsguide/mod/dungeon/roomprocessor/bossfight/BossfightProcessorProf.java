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
import com.mojang.authlib.properties.Property;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class BossfightProcessorProf extends GeneralBossfightProcessor {
    public BossfightProcessorProf(boolean isMasterMode) {
        super(isMasterMode ? "MASTERMODE_CATACOMBS_FLOOR_THREE" : "CATACOMBS_FLOOR_THREE");
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("start")
                // "§r§c[BOSS] The Professor§r§f: I was burdened with terrible news recently...§r"
                .signatureMsg("[BOSS] The Professor: I was burdened with terrible news recently...")
                .nextPhase("fight-1").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("fight-1")
                // "§r§c[BOSS] The Professor§r§f: I'll show you real power!§r"
                .signatureMsg("[BOSS] The Professor: I'll show you real power!")
                .nextPhase("first-defeat").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("first-defeat")
                // "§r§c[BOSS] The Professor§r§f: Oh? You found my Guardians' one weakness?§r"
                .signatureMsg("[BOSS] The Professor: Oh? You found my Guardians' one weakness?")
                .nextPhase("fight-2").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("fight-2")
                // "§r§c[BOSS] The Professor§r§f: This time I'll be your opponent!§r"
                .signatureMsg("[BOSS] The Professor: This time I'll be your opponent!")
                .nextPhase("second-defeat").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("second-defeat")
                // "§r§c[BOSS] The Professor§r§f: I see. You have forced me to use my ultimate technique.§r"
                .signatureMsg("[BOSS] The Professor: I see. You have forced me to use my ultimate technique.")
                .nextPhase("fight-3").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("fight-3")
                // "§r§c[BOSS] The Professor§r§f: The process is irreversible, but I'll be stronger than a Wither now!§r"
                .signatureMsg("[BOSS] The Professor: The process is irreversible, but I'll be stronger than a Wither now!")
                .nextPhase("final-defeat").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("final-defeat")
                // "§r§c[BOSS] The Professor§r§f: What?! My Guardian power is unbeatable!§r"
                .signatureMsg("[BOSS] The Professor: What?! My Guardian power is unbeatable!").build()
        );
        this.isMasterMode = isMasterMode;
    }

    private boolean isMasterMode;
    @Override
    public List<HealthData> getHealths() {
        List<HealthData> healths = new ArrayList<HealthData>();
        {
            long health = 0;
            if (profStand != null) {
                String healthPart = TextUtils.getVisibleText(profStand.getName()).split(" ")[3];
                health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
            }
            healths.add(new HealthData("The Professor", (int) health, isMasterMode ? 600000000 :3000000, this.getCurrentPhase().startsWith("fight-") && !this.getCurrentPhase().equals("fight-1")));
        }
        if (!getCurrentPhase().equals("second-defeat") && !getCurrentPhase().equals("fight-3") && !getCurrentPhase().equals("final-defeat")) {
            {
                long health = 0;
                if (healthyGuard != null) {
                    String healthPart = TextUtils.getVisibleText(healthyGuard.getName()).split(" ")[3];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("Healthy Guardian", (int) health, isMasterMode ? 120000000 : 1000000, this.getCurrentPhase().equals("fight-1")));
            }
            {
                long health = 0;
                if (chaosGuard != null) {
                    String healthPart = TextUtils.getVisibleText(chaosGuard.getName()).split(" ")[3];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("Chaos Guardian", (int) health, isMasterMode ? 120000000 : 1000000, this.getCurrentPhase().equals("fight-1")));
            }
            {
                long health = 0;
                if (laserGuard != null) {
                    String healthPart = TextUtils.getVisibleText(laserGuard.getName()).split(" ")[3];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("Laser Guardian", (int) health, isMasterMode ? 120000000 : 1000000, this.getCurrentPhase().equals("fight-1")));
            }
            {
                long health = 0;
                if (reinforcedGuard != null) {
                    String healthPart = TextUtils.getVisibleText(reinforcedGuard.getName()).split(" ")[3];
                    health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
                }
                healths.add(new HealthData("Reinforced Guardian", (int) health, isMasterMode ? 140000000 : 1000000, this.getCurrentPhase().equals("fight-1")));
            }
        }
        return healths;
    }

    @Override
    public String getBossName() {
        return "The Professor";
    }

    private ArmorStand profStand;
    private ArmorStand laserGuard;
    private ArmorStand chaosGuard;
    private ArmorStand reinforcedGuard;
    private ArmorStand healthyGuard;
    private static final ComponentMatcher PROFESSOR_STAND = ComponentMatcher.compile("§5\uE073 §cThe Professor");
    private static final ComponentMatcher HEALTHY_GUARDIAN = ComponentMatcher.compile("§cHealthy Guardian");
    private static final ComponentMatcher CHAOS_GUARDIAN = ComponentMatcher.compile("§cChaos Guardian");
    private static final ComponentMatcher LASER_GUARDIAN = ComponentMatcher.compile("§cLaser Guardian");
    private static final ComponentMatcher REINFORCED_GUARDIAN = ComponentMatcher.compile("§cReinforced Guardian");
    private static final ComponentMatcher PROFESSOR = ComponentMatcher.compile("^The Professor$");

    @Override
    public void onEntityUpdate(LivingTickEvent updateEvent) {
        if (updateEvent.entityLiving instanceof ArmorStand) {
            if (PROFESSOR_STAND.matches(updateEvent.entityLiving.getName()))
                profStand = (ArmorStand) updateEvent.entityLiving;
            else if (HEALTHY_GUARDIAN.matches(updateEvent.entityLiving.getName()))
                healthyGuard = (ArmorStand) updateEvent.entityLiving;
            else if (CHAOS_GUARDIAN.matches(updateEvent.entityLiving.getName()))
                chaosGuard = (ArmorStand) updateEvent.entityLiving;
            else if (LASER_GUARDIAN.matches(updateEvent.entityLiving.getName()))
                laserGuard = (ArmorStand) updateEvent.entityLiving;
            else if (REINFORCED_GUARDIAN.matches(updateEvent.entityLiving.getName()))
                reinforcedGuard = (ArmorStand) updateEvent.entityLiving;
        }
        if (updateEvent.entityLiving instanceof Guardian) {
            boolean xB = Math.abs(updateEvent.entityLiving.getX() - 14.5) < 0.01;
            boolean xS = Math.abs(updateEvent.entityLiving.getX() - -11.5) < 0.01;
            boolean zB = Math.abs(updateEvent.entityLiving.getZ() - 14.5) < 0.01;
            boolean zS = Math.abs(updateEvent.entityLiving.getZ() - -11.5) < 0.01;
            boolean yE = Math.abs(updateEvent.entityLiving.getY() - 72.5) < 0.01;

            if (getCurrentPhase().equals("fight-3")) {
                // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
                if (profStand != null && profStand.blockPosition().distSqr(updateEvent.entityLiving.blockPosition().offset(0, 2, 0)) < 5) {
                    mapping.put(updateEvent.entityLiving.getId(), 23);
                }
            }

            if (yE && xB && zB) {
                mapping.put(updateEvent.entityLiving.getId(), 18);
            } else if (yE && xB && zS) {
                mapping.put(updateEvent.entityLiving.getId(), 19);
            } else if (yE && xS && zB) {
                mapping.put(updateEvent.entityLiving.getId(), 17);
            } else if (yE && xS && zS) {
                mapping.put(updateEvent.entityLiving.getId(), 20);
            } else if (!mapping.containsKey(updateEvent.entityLiving.getId())) {
                mapping.put(updateEvent.entityLiving.getId(), updateEvent.entityLiving instanceof ElderGuardian ? 21 : 22);
            }
        }
    }


    private Map<Integer, Integer> mapping = new HashMap<>();

    @Override
    public MarkerData convertToMarker(Entity entity) {
        if (entity instanceof RemotePlayer) {
            if (PROFESSOR.matches(entity.getName())) {
                return MarkerData.fromEntity(entity, MarkerData.MobType.BOSS, 16);
            }
        } else if (entity instanceof Guardian) {
            if (entity.isInvisible()) return null;
            Integer val = mapping.get(entity.getId());
            if (val == null) return null;
            return MarkerData.fromEntity(entity, val == 23 ? MarkerData.MobType.BOSS : val > 20 ? MarkerData.MobType.ENEMIES : MarkerData.MobType.MINIBOSS, val); // Rogue
        }
        return null;
    }
}
