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

package kr.syeyoung.dungeonsguide.mod.dungeon.actions;

import net.minecraft.world.level.block.state.BlockState;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.actions.route.RoomState;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPointSet;
import kr.syeyoung.dungeonsguide.mod.pathfinding.TSPCache;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.RoomPresetPathPlanner;
import lombok.Data;
import lombok.EqualsAndHashCode;
import net.minecraft.world.level.block.Blocks;

@Data
@EqualsAndHashCode(callSuper=false)
public class ActionBreakWithSuperBoom extends AbstractAction {
    private OffsetPointSet target;

    @Override
    public boolean isComplete(DungeonRoom dungeonRoom) {
        BlockState block = target.getOffsetPointList().get(0).getBlock(dungeonRoom);
        return block != null && block.isAir();
    }

    public ActionBreakWithSuperBoom(OffsetPointSet target) {
        this.target = target;
    }

    @Override
    public String toString() {
        return "BreakWithSuperboom\n- target: "+target.toString();
    }

    @Override
    public double evalulateCost(RoomState state, DungeonRoom room, TSPCache tspCache, RoomPresetPathPlanner pathPlanner) {
        return 10;
    }
}
