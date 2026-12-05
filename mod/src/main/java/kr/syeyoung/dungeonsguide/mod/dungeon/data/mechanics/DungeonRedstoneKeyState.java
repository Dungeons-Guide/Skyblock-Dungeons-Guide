/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2024  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.AbstractSkullBlock;
import kr.syeyoung.dungeonsguide.mod.render.world.DGRenderStateContainer;
import com.google.common.collect.Sets;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.PrecalculatedStonk;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicData;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics.dunegonmechanic.DungeonMechanicState;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.tree.ActionDAGBuilder;
import kr.syeyoung.dungeonsguide.mod.pathfinding.abilitysetting.AlgorithmSetting;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.GeneralRoomProcessor;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import lombok.Data;
import lombok.Setter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;

import java.awt.*;
import java.util.*;
import java.util.List;

@Data
public class DungeonRedstoneKeyState implements DungeonMechanicState {
    private final DungeonRedstoneKeyData data;
    private final DungeonRoom room;

    public DungeonRedstoneKeyState(DungeonRedstoneKeyData data, DungeonRoom room) {
        this.data = data;
        this.room = room;
    }

    @Override
    public void buildAction(String action, ActionDAGBuilder builder, AlgorithmSetting algorithmSetting) throws PathfindImpossibleException {
        if (action.equals(getCurrentState())) return;
        if (action.equalsIgnoreCase("navigate")) {
            builder = builder
                    .requires(new ActionMoveNearestAir(getRepresentingPoint()), algorithmSetting);
            for (String str : data.preRequisite) {
                if (str.isEmpty()) continue;
                builder.optional(new ActionChangeState(str.split(":")[0], str.split(":")[1]), algorithmSetting);
            }
            ;
        }

        if (!("obtained-self".equalsIgnoreCase(action) || "placed".equalsIgnoreCase(action)))
            throw new PathfindImpossibleException(action + " is not valid state for secret");

        if (action.equalsIgnoreCase("obtained-self")) {
            if (!getCurrentState().equalsIgnoreCase("unobtained")) {
                throw new PathfindImpossibleException(action + " is not valid state for secret");
            }

            if (data.secretCache != null)
                ActionUtils.buildActionMoveAndClick(builder, room, data.secretCache, data.preRequisite, Collections.emptyList(), algorithmSetting);
            else
                ActionUtils.buildActionMoveAndClick(builder, room, data.secretPoint, builder1 -> {
                    for (String str : data.preRequisite) {
                        if (str.isEmpty()) continue;
                        builder1.optional(new ActionChangeState(str.split(":")[0], str.split(":")[1]), algorithmSetting);
                    }
                    return null;
                }, algorithmSetting);
        } else { // placed
            if (!getCurrentState().equalsIgnoreCase("obtained-self")) {
                throw new PathfindImpossibleException(action + " is not valid state for secret");
            }
            builder.requires(new ActionChangeState(data.triggering, "triggered"), algorithmSetting);
        }
    }

    @Override
    public void highlight(DGRenderStateContainer container, Color color, String name, float partialTicks) {
        BlockPos pos = data.secretPoint.getBlockPos(room);
        RenderUtils.highlightBlockStencil(container, pos, partialTicks, color, false);
        RenderUtils.drawTextAtWorld(container, name, pos.getX() + 0.5f, pos.getY() + 0.75f, pos.getZ() + 0.5f, 0xFFFFFFFF, 0.03f, false, true, partialTicks);
        RenderUtils.drawTextAtWorld(container, getCurrentState(), pos.getX() + 0.5f, pos.getY() + 0.25f, pos.getZ() + 0.5f, 0xFFFFFFFF, 0.03f, false, true, partialTicks);


        if (data.secretCache != null && FeatureRegistry.DEBUG_ST.isEnabled())
            data.secretCache.render(container, partialTicks, room);
    }

    @Setter
    private boolean didClickOnRedstoneKey = false;

    @Override
    public String getCurrentState() {

        if (data.triggering == null) data.triggering = "null";
        DungeonMechanicState mechanic = room.getMechanics().get(data.triggering);
        if (mechanic == null) {
            return "undeterminable";
        }
        String state = mechanic.getCurrentState();
        if ("triggered".equalsIgnoreCase(state)) {
            return "placed";
        }
        if (didClickOnRedstoneKey) {
            return "obtained-self";
        }
        BlockState block = data.secretPoint.getBlock(room);
        if (block != null && block.getBlock() instanceof AbstractSkullBlock) {
            return "unobtained";
        }
        return "obtained-other";
    }

    @Override
    public Set<String> getAvailableActions() {
        String currentState = getCurrentState();
        if (currentState.equalsIgnoreCase("obtained-self")) {
            return Sets.newHashSet("placed", "navigate");
        }
        if (currentState.equalsIgnoreCase("unobtained")) {
            return Sets.newHashSet("obtained-self", "navigate");
        }
        return Sets.newHashSet("navigate");
    }

    @Override
    public Set<String> getTotalPossibleStates() {
        return Sets.newHashSet("placed", "obtained-self", "unobtained", "obtained-other");
    }

    @Override
    public OffsetPoint getRepresentingPoint() {
        return data.secretPoint;
    }

    @Data
    public static class DungeonRedstoneKeyData implements DungeonMechanicData {
        private OffsetPoint secretPoint = new OffsetPoint(0, 0, 0);
        private PrecalculatedStonk secretCache;
        private List<String> preRequisite = new ArrayList<String>();
        private String triggering = "";


        public DungeonRedstoneKeyData() {
        }

        @Override
        public DungeonRedstoneKeyState createState(DungeonRoom room) {
            return new DungeonRedstoneKeyState(this, room);
        }

        @Override
        public DungeonRedstoneKeyData clone() throws CloneNotSupportedException {
            DungeonRedstoneKeyData data = new DungeonRedstoneKeyData();
            data.secretPoint = (OffsetPoint) secretPoint.clone();
            data.triggering = triggering;
            data.secretCache = secretCache;
            data.preRequisite = new ArrayList<String>(preRequisite);
            ;
            return data;
        }
    }
}
