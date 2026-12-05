/*
 *     Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 *     Copyright (C) 2021  cyoung06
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

package kr.syeyoung.dungeonsguide.mod.dungeon.data.mechanics;

import kr.syeyoung.dungeonsguide.mod.render.world.DGRenderStateContainer;
import com.google.common.collect.Sets;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPointSet;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Data
public class DungeonFakeChestTrapState implements DungeonMechanicState {
    private final DungeonFakeChestTrapData data;
    private final DungeonRoom room;



    public DungeonFakeChestTrapState(DungeonFakeChestTrapData data, DungeonRoom room) {
        this.data = data;
        this.room = room;
    }



    @Override
    public void buildAction(String action, ActionDAGBuilder builder, AlgorithmSetting algorithmSetting) throws PathfindImpossibleException {
        if (action.equalsIgnoreCase("navigate")) {
            builder = builder
                    .requires(new ActionMoveNearestAir(getRepresentingPoint()), algorithmSetting);
            for (String str : data.preRequisite) {
                if (str.isEmpty()) continue;
                builder.requires(new ActionChangeState(str.split(":")[0], str.split(":")[1]), algorithmSetting);
            }
            return;
        }
        if (!"triggered".equalsIgnoreCase(action)) {
            throw new PathfindImpossibleException(action + " is not valid state for tomb");
        }
        if (!isBlocking(room)) {
            return;
        }

        if (data.chestCache != null)
            ActionUtils.buildActionMoveAndClick(builder, room, data.chestCache, data.preRequisite, Collections.emptyList(), algorithmSetting);
        else
            ActionUtils.buildActionMoveAndClick(builder, room, data.chest, builder1 -> {
                for (String str : data.preRequisite) {
                    if (str.isEmpty()) continue;
                    builder1.optional(new ActionChangeState(str.split(":")[0], str.split(":")[1]), algorithmSetting);
                }
                return null;
            }, algorithmSetting);

    }

    @Override
    public void highlight(DGRenderStateContainer container, Color color, String name, float partialTicks) {
        if (data.tnts.getOffsetPointList().isEmpty()) return;
        OffsetPoint firstPoint = data.tnts.getOffsetPointList().get(0);
        BlockPos pos = data.chest.getBlockPos(room);
        RenderUtils.highlightBlockStencil(container, pos, partialTicks, color, false);
        RenderUtils.drawTextAtWorld(container, name, pos.getX() + 0.5f, pos.getY() + 0.75f, pos.getZ() + 0.5f, 0xFFFFFFFF, 0.03f, false, true, partialTicks);
        RenderUtils.drawTextAtWorld(container, getCurrentState(), pos.getX() + 0.5f, pos.getY() + 0.25f, pos.getZ() + 0.5f, 0xFFFFFFFF, 0.03f, false, true, partialTicks);

        List<BlockPos> list = new ArrayList<>();
        for (OffsetPoint offsetPoint : data.tnts.getOffsetPointList()) {
            list.add(offsetPoint.getBlockPos(room));
        }
        RenderUtils.highlightBlocksStencil(container, list, partialTicks, color, false);

        if (data.chestCache != null && FeatureRegistry.DEBUG_ST.isEnabled())
            data.chestCache.render(container, partialTicks, room);
    }

    public boolean isBlocking(DungeonRoom dungeonRoom) {
        for (OffsetPoint offsetPoint : data.tnts.getOffsetPointList()) {
            BlockState block = offsetPoint.getBlock(dungeonRoom);
            if (block == null || !block.isAir()) return true;
        }
        return false;
    }

    @Override
    public String getCurrentState() {
        BlockState b = Blocks.AIR.defaultBlockState();
        if (!data.tnts.getOffsetPointList().isEmpty())
            b = data.tnts.getOffsetPointList().get(0).getBlock(room);
        return b != null && b.isAir() ? "triggered" : "untriggered";
    }

    @Override
    public Set<String> getAvailableActions() {
        return isBlocking(room) ? Sets.newHashSet("triggered", "navigate") : Sets.newHashSet("navigate");
    }

    @Override
    public Set<String> getTotalPossibleStates() {
        return Sets.newHashSet("triggered", "untriggered");
    }


    @Override
    public OffsetPoint getRepresentingPoint() {
        return data.chest;
    }

    @Data
    public static class DungeonFakeChestTrapData implements DungeonMechanicData {
        private OffsetPointSet tnts = new OffsetPointSet();
        private OffsetPoint chest = new OffsetPoint(0, 0, 0);
        private PrecalculatedStonk chestCache;
        private List<String> preRequisite = new ArrayList<>();


        public DungeonFakeChestTrapData() {
        }

        @Override
        public DungeonFakeChestTrapState createState(DungeonRoom room) {
            return new DungeonFakeChestTrapState(this, room);
        }

        public DungeonFakeChestTrapData clone() throws CloneNotSupportedException {
            DungeonFakeChestTrapData data = new DungeonFakeChestTrapData();
            data.tnts = (OffsetPointSet) tnts.clone();
            data.chest = (OffsetPoint) chest.clone();
            data.preRequisite = new ArrayList<>(preRequisite);
            data.chestCache = chestCache;
            ;
            return data;
        }
    }
}
