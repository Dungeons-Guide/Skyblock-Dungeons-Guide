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
import lombok.AllArgsConstructor;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class BossfightProcessorBonzo extends GeneralBossfightProcessor {
    public BossfightProcessorBonzo(boolean isMasterMode) {
        super(isMasterMode ? "MASTERMODE_CATACOMBS_FLOOR_ONE" : "CATACOMBS_FLOOR_ONE");
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("start")
                // "§r§c[BOSS] Bonzo §r§f: Gratz for making it this far, but I’m basically unbeatable.§r"
                .signatureMsg("[BOSS] Bonzo : Gratz for making it this far, but I’m basically unbeatable.")
                .nextPhase("fight-1").build()
        );

        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("fight-1")
                // "§r§c[BOSS] Bonzo §r§f: I can summon lots of undead! Check this out.§r"
                .signatureMsg("[BOSS] Bonzo : I can summon lots of undead! Check this out.")
                .nextPhase("first-defeat").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("first-defeat")
                // "§r§c[BOSS] Bonzo §r§f: Oh I'm dead!§r"
                // "§r§c[BOSS] Bonzo §r§f: Hoho, looks like you killed me!§r"
                .signatureMsg("[BOSS] Bonzo : Oh I'm dead!").signatureMsg("[BOSS] Bonzo : Hoho, looks like you killed me!")
                .nextPhase("fight-2").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("fight-2")
                // "§r§c[BOSS] Bonzo §r§f: Sike§r"
                // "§r§c[BOSS] Bonzo §r§f: I can revive myself and become much stronger!§r"
                .signatureMsg("[BOSS] Bonzo : Sike").signatureMsg("[BOSS] Bonzo : I can revive myself and become much stronger!")
                .nextPhase("final-defeat").build()
        );
        addPhase(GeneralBossfightProcessor.PhaseData.builder()
                .phase("final-defeat")
                // "§r§c[BOSS] Bonzo §r§f: Alright, maybe I'm just weak after all..§r"
                .signatureMsg("[BOSS] Bonzo : Alright, maybe I'm just weak after all..").build()
        );
        this.isMasterMode = isMasterMode;
    }
    private boolean isMasterMode;

    @Override
    public List<HealthData> getHealths() {
        List<HealthData> healths = new ArrayList<HealthData>();
        long health = 0;
        if (bonzoStand != null) {
            String healthPart = TextUtils.getVisibleText(bonzoStand.getName()).split(" ")[2];
            health = TextUtils.reverseFormat(healthPart.substring(0, healthPart.length() - 1));
        }
        healths.add(new HealthData("Bonzo", (int) health,isMasterMode? 200_000_000: 250000 , this.getCurrentPhase().startsWith("fight-")));
        return healths;
    }

    @Override
    public String getBossName() {
        return "Bonzo";
    }

    private ArmorStand bonzoStand;


    private static final Identifier UNDEAD = Identifier.parse("dungeonsguide:map/bossfight/f1/undead.png");
    private static final Identifier BONZO = Identifier.parse("dungeonsguide:map/bossfight/f1/bonzo.png");

    private static final ComponentMatcher UNDEAD_NAME = ComponentMatcher.compile("^Undead $");
    private static final ComponentMatcher BONZO_NAME = ComponentMatcher.compile("^Bonzo $");
    private static final ComponentMatcher BONZO_STAND = ComponentMatcher.compile("§5\uE073 §cBonzo");

    @Override
    public MarkerData convertToMarker(Entity entity) {
        if (entity instanceof RemotePlayer) {
            if (UNDEAD_NAME.matches(entity.getName())) {
                return MarkerData.fromEntity(entity, MarkerData.MobType.ENEMIES, 4);
            } else if (BONZO_NAME.matches(entity.getName())){
                return MarkerData.fromEntity(entity, MarkerData.MobType.ENEMIES, Arrays.asList("start", "fight-1", "first-defeat").contains(getCurrentPhase()) ? 0 : 1);
            }
        }
        return null;
    }

    @Override
    // §e﴾ §c§lBonzo§r §e71k§c❤ §e﴿
    // §e﴾ §c§lBonzo§r §a250k§c❤ §e﴿
    // Now I'm convinced name format is always the same
    public void onEntityUpdate(LivingTickEvent updateEvent) {
        if (BONZO_STAND.matches(updateEvent.entityLiving.getName()) && updateEvent.entityLiving instanceof ArmorStand) {
            bonzoStand = (ArmorStand) updateEvent.entityLiving;
        }
    }
}
