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

import net.minecraft.world.level.block.state.BlockState;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import net.minecraft.client.Minecraft;
import com.google.common.base.Predicate;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPoint;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPointSet;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDiagnostics;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.List;
import java.util.*;

public class RoomProcessorIcePath extends GeneralRoomProcessor {

    private int[][] map;
    private OffsetPoint[][] map2;
    private final Set<OffsetPoint> endNode = new HashSet<OffsetPoint>();

    private final List<BlockPos> solution = new ArrayList<BlockPos>();

    private BlockPos lastSilverfishLoc;
    private int sameTick;

    private Entity silverfish;

    private boolean err;

    public RoomProcessorIcePath(DungeonRoom dungeonRoom) {
        super(dungeonRoom);
        findSilverFishAndDoStuff();
    }

    public void findSilverFishAndDoStuff() {
        final BlockPos low = getDungeonRoom().getRoomBounds().getMin();
        final BlockPos high = getDungeonRoom().getRoomBounds().getMax();
        Level level = Minecraft.getInstance().level;
        AABB roomBox = new AABB(low.getX(), level.getMinY(), low.getZ(), high.getX() + 1, level.getMaxY() + 1, high.getZ() + 1);
        List<Silverfish> silverfishs = level.getEntitiesOfClass(Silverfish.class, roomBox, new Predicate<Silverfish>() {
            @Override
            public boolean apply(@Nullable Silverfish input) {
                if (input.isInvisible()) return false;
                // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
                BlockPos pos = input.blockPosition();
                return low.getX() < pos.getX() && pos.getX() < high.getX()
                        && low.getZ() < pos.getZ() && pos.getZ() < high.getZ();
            }
        });

        if (!silverfishs.isEmpty()) silverfish = silverfishs.get(0);
        if (silverfishs.isEmpty()) {
            err = true;
            return;
        }
        try {
            buildMap();
            err = false;
        } catch (Exception e) {
            FeatureCollectDiagnostics.queueSendLogAsync(e);
            e.printStackTrace();
            err = true;
            return;
        }
    }

    private void buildMap() {
        int width = (Integer) getDungeonRoom().getDungeonRoomInfo().getProperties().get("width");
        int height = (Integer) getDungeonRoom().getDungeonRoomInfo().getProperties().get("height");
        OffsetPointSet ops = (OffsetPointSet) getDungeonRoom().getDungeonRoomInfo().getProperties().get("board");
        OffsetPointSet endNodes = (OffsetPointSet) getDungeonRoom().getDungeonRoomInfo().getProperties().get("endnodes");
        map2 = new OffsetPoint[width][height];
        map = new int[width][height];
        for (int y = 0; y < height; y ++) {
            for (int x =0; x < width; x++) {
                OffsetPoint op = ops.getOffsetPointList().get(y * width + x);
                map2[y][x] = op;
                BlockState block = op.getBlock(getDungeonRoom());
                map[y][x] = block != null && block.isAir() ? 0 : 1;
            }
        }
        endNode.addAll(endNodes.getOffsetPointList());
    }

    public void tick() {
        super.tick();
        if (err || silverfish.isRemoved()) {
            findSilverFishAndDoStuff();
            if (err) return;
        }
        // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
        if (silverfish.blockPosition().equals(lastSilverfishLoc)) {
            if (sameTick < 10) {
                sameTick ++;
                return;
            } else if (sameTick == 10) {
                sameTick ++;
                // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
                Point silverfish = getPointOfSilverFishOnMap(this.silverfish.blockPosition());
                List<Point> tempSol = solve(map, silverfish.x, silverfish.y, new Predicate<Point>() {
                    @Override
                    public boolean apply(@Nullable Point input) {
                        return endNode.contains(map2[input.y][input.x]);
                    }
                });
                {
                    solution.clear();
                    for (Point point : tempSol) {
                        solution.add(map2[point.y][point.x].getBlockPos(getDungeonRoom()));
                    }
                }

            }
        } else {
            sameTick = 0;
        }

        // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
        lastSilverfishLoc = silverfish.blockPosition();
    }


    @Override
    public void drawWorld(RenderWorldEvent event) {
        super.drawWorld(event);
        if (!FeatureRegistry.SOLVER_SILVERFISH.isEnabled()) return;
        if (!err)
        RenderUtils.drawLines(event.container, solution, FeatureRegistry.SOLVER_SILVERFISH.getLineColor(), (float) FeatureRegistry.SOLVER_SILVERFISH.getLineWidth(), event.partialTicks, true);
    }

    public Point getPointOfSilverFishOnMap(BlockPos blockPos) {
        for (int y = 0; y < map.length; y ++) {
            for (int x = 0; x < map[0].length; x++) {
                if (map2[y][x].getBlockPos(getDungeonRoom()).equals(blockPos))
                    return new Point(x,y);
            }
        }
        return null;
    }


    // Taken from https://stackoverflow.com/a/55271133 and modified to suit our needs
    // Answer by ofekp (https://stackoverflow.com/users/4295037/ofekp)
    public static List<Point> solve(int[][] board, int startX, int startY, Predicate<Point> finishLinePredicate) {
        Point startPoint = new Point(startX, startY);

        LinkedList<Point> queue = new LinkedList<Point>();
        Point[][] boardSearch = new Point[board.length][board[0].length];

        queue.addLast(new Point(startX, startY));
        boardSearch[startY][startX] = startPoint;

        while (queue.size() != 0) {
            Point currPos = queue.pollFirst();
            for (Direction dir : Direction.values()) {
                Point nextPos = move(board, boardSearch, currPos, dir);
                if (nextPos != null) {
                    queue.addLast(nextPos);
                    boardSearch[nextPos.y][nextPos.x] = new Point(currPos.x, currPos.y);
                    if (finishLinePredicate.apply(nextPos)) {
                        List<Point> route = new ArrayList<Point>();
                        Point tmp = currPos;
                        route.add(nextPos);
                        route.add(currPos);
                        while (tmp != startPoint) {
                            tmp = boardSearch[tmp.y][tmp.x];
                            route.add(tmp);
                        }
                        return route;
                    }
                }
            }
        }
        return Collections.emptyList();
    }

    public static Point move(int[][] board, Point[][] boardSearch, Point currPos, Direction dir) {
        int x = currPos.x;
        int y = currPos.y;

        int diffX = dir.dx;
        int diffY = dir.dy;

        int i = 1;
        while (x + i * diffX >= 0 && x + i * diffX < board[0].length
                && y + i * diffY >= 0 && y + i * diffY < board.length
                && board[y + i * diffY][x + i * diffX] != 1) {
            i++;
        }
        i--;

        if (boardSearch[y + i * diffY][x + i * diffX] != null) {
            return null;
        }

        return new Point(x + i * diffX, y + i * diffY);
    }

    @Getter
    @AllArgsConstructor
    public enum Direction {
        LEFT(-1,0),
        RIGHT(1,0),
        UP(0,-1),
        DOWN(0,1);

        int dx, dy;
    }


    public static class Generator implements RoomProcessorGenerator<RoomProcessorIcePath> {
        @Override
        public RoomProcessorIcePath createNew(DungeonRoom dungeonRoom) {
            RoomProcessorIcePath defaultRoomProcessor = new RoomProcessorIcePath(dungeonRoom);
            return defaultRoomProcessor;
        }
    }
}
