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

package kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.boxpuzzle;

import kr.syeyoung.dungeonsguide.mod.events.impl.RenderHUDEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RenderWorldEvent;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.LegacyBlock;

import kr.syeyoung.dungeonsguide.mod.dungeon.data.OffsetPointSet;
import kr.syeyoung.dungeonsguide.mod.chat.ChatTransmitter;
import kr.syeyoung.dungeonsguide.mod.config.types.AColor;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.GeneralRoomProcessor;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomprocessor.RoomProcessorGenerator;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDiagnostics;
import kr.syeyoung.dungeonsguide.mod.utils.RenderUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.*;
import kr.syeyoung.dungeonsguide.mod.dungeon.world.DGWorld;

import java.awt.*;
import java.util.List;
import java.util.Queue;
import java.util.*;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;

public class RoomProcessorBoxSolver extends GeneralRoomProcessor {


    private BlockPos[][] poses = new BlockPos[7][7];
    private boolean bugged= true;

    private BoxPuzzleSolvingThread puzzleSolvingThread;

    public RoomProcessorBoxSolver(DungeonRoom dungeonRoom) {
        super(dungeonRoom);

        OffsetPointSet ops = (OffsetPointSet) dungeonRoom.getDungeonRoomInfo().getProperties().get("board");
        try {
            if (ops != null) {
                for (int y = 0; y < 7; y++) {
                    for (int x = 0; x < 7; x++) {
                        poses[y][x] = ops.getOffsetPointList().get(y * 7 + x).getBlockPos(dungeonRoom);
                    }
                }
                bugged = false;
            }
        } catch (Exception e) {
            FeatureCollectDiagnostics.queueSendLogAsync(e);
            e.printStackTrace();
        }
    }

    private byte[][] buildCurrentState() {
        DGWorld w = getDungeonRoom().getContext().getWorld();
        byte[][] board = new byte[poses.length][poses[0].length];
        for (int y = 0; y < poses.length; y++) {
            for (int x = 0; x < poses[0].length; x++) {
                if (y == 6) {
                    board[y][x] = -1;
                    continue;
                }
                BlockPos pos = poses[y][x];
                BlockState b = w.getBlockState(pos);
                if (LegacyBlock.AIR.is(b))
                    board[y][x] = 0;
                else
                    board[y][x] = 1;
            }
        }
        return board;
    }

    private boolean calcReq = true;

    private boolean calcDone= false;
    private boolean calcDone2 = false;
    private int step = 0;
    private byte[][] lastState;

    @Override
    public void tick() {
        super.tick();
        if (!FeatureRegistry.SOLVER_BOX.isEnabled()) return;
        if (bugged) return;
        byte[][] currBoard = buildCurrentState();
        if (puzzleSolvingThread == null) {
            calcDone = false;
            puzzleSolvingThread = new BoxPuzzleSolvingThread(currBoard, 0, 6, new Runnable() {
                @Override
                public void run() {
                    calcDone = true;
                    calcDone2 = true;
                }
            });
            puzzleSolvingThread.start();
        }
        if (calcReq) {
            OffsetPointSet ops = (OffsetPointSet) getDungeonRoom().getDungeonRoomInfo().getProperties().get("board");
                if (ops != null) {
                    poses = new BlockPos[7][7];
                    for (int y = 0; y < 7; y++) {
                        for (int x = 0; x < 7; x++) {
                            poses[y][x] = ops.getOffsetPointList().get(y * 7 + x).getBlockPos(getDungeonRoom());
                        }
                    }
                    bugged = false;
                }

            calcDone = false;
            if (puzzleSolvingThread != null)
                puzzleSolvingThread.interrupt();
            puzzleSolvingThread = new BoxPuzzleSolvingThread(currBoard, 0, 6, new Runnable() {
                @Override
                public void run() {
                    calcDone = true;
                    calcDone2 = true;
                }
            });
            puzzleSolvingThread.start();
            calcReq = false;
        }

        boolean pathFindReq = false;
        if (calcDone2) {
            BoxPuzzleSolvingThread.Route semi_solution = puzzleSolvingThread.solution;
            if (semi_solution == null) {
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §eBox Solver §7:: §cCouldn't find solution involving less than 20 box moves within 3m concurrent possibility"));
                step = 0;
                calcDone2 = false;
                pathFindReq = true;
                totalPath = new LinkedList<BlockPos>();
                totalPushedBlocks = new LinkedList<BlockPos>();
                solution = new LinkedList<BoxPuzzleSolvingThread.BoxMove>();
                return;
            } else{
                solution = semi_solution.boxMoves;
                ChatTransmitter.addToQueue(Component.literal("§eDungeons Guide §7:: §eBox Solver §7:: Solution Found!"));
            }
            step = 0;
            lastState = currBoard;
            calcDone2 = false;
            pathFindReq = true;

            calcTotalPath();
        }

        if (lastState == null) return;
        boolean moved = false;
        label:
        for (int y = 0 ; y < currBoard.length; y++) {
            for (int x = 0; x < currBoard[y].length; x++) {
                if (lastState[y][x] != currBoard[y][x]) {
                    moved = true;
                    lastState = currBoard;
                    break label;
                }
            }
        }

        if (moved) {
            step++;
        }

        Point player = getPlayerPos(currBoard);
        // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
        boolean currYState = Minecraft.getInstance().player.blockPosition().getY() < 68;
        if (((currYState && !player.equals(lastPlayer)) || (currYState != yState) || (moved) || pathFindReq) && solution != null) {
            Point target = null;
            if (step < solution.size()) {
                BoxPuzzleSolvingThread.BoxMove boxMove = solution.get(step);
                target = new Point(boxMove.x - boxMove.dx, boxMove.y - boxMove.dy);
            }
            List<Point> semi_pathFound = pathfind(currBoard, player, target);
            pathFound = new LinkedList<BlockPos>();
            for (Point point : semi_pathFound) {
                pathFound.add(poses[point.y][point.x].offset(0,-1,0));
            }

            lastPlayer = player;
            yState = currYState;
        }

    }

    public void calcTotalPath() {
        Point player = new Point(0,6);
        totalPath = new LinkedList<BlockPos>();
        totalPushedBlocks = new LinkedList<BlockPos>();
        byte[][] currBoard = buildCurrentState();
        for (int i = 0; i <= solution.size(); i++) {
            Point target = null;
            BoxPuzzleSolvingThread.BoxMove boxMove = null;
            if (i < solution.size()) {
                boxMove = solution.get(i);
                target = new Point(boxMove.x - boxMove.dx, boxMove.y - boxMove.dy);
            }
            List<Point> semi_pathFound = pathfind(currBoard, player, target);
            for (int i1 = semi_pathFound.size() - 1; i1 >= 0; i1--) {
                Point point = semi_pathFound.get(i1);
                totalPath.add(poses[point.y][point.x].offset(0, -1, 0));
            }

            player = target;
            if (boxMove != null) {
                BoxPuzzleSolvingThread.push(currBoard, boxMove.x, boxMove.y, boxMove.dx, boxMove.dy);
                int fromX = boxMove.x - boxMove.dx;
                int fromY = boxMove.y - boxMove.dy;

                BlockPos pos = poses[fromY][fromX];
                BlockPos pos2 = poses[boxMove.y][boxMove.x];
                BlockPos dir = pos.subtract(pos2);
                dir = new BlockPos(Mth.clamp(dir.getX(), -1,1), 0, Mth.clamp(dir.getZ(), -1, 1));

                BlockPos highlight = pos2.offset(dir);
                totalPushedBlocks.add(highlight);
            }
        }
    }

    private boolean yState = true;
    public Point getPlayerPos(byte[][] map) {
        // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
        BlockPos playerPos = Minecraft.getInstance().player.blockPosition();
        int minDir = Integer.MAX_VALUE;
        Point pt = null;
        for (int y = 0; y < poses.length; y++) {
            for (int x = 0; x < poses[0].length; x++) {
                if (map[y][x] == 1) continue;
                int dir = (int) poses[y][x].distSqr(playerPos);
                if (dir < minDir) {
                    minDir = dir;
                    pt = new Point(x,y);
                }
            }
        }
        return pt;
    }

    private List<BoxPuzzleSolvingThread.BoxMove> solution;
    private List<BlockPos> pathFound;
    private List<BlockPos> totalPath;
    private List<BlockPos> totalPushedBlocks;
    private Point lastPlayer;

    private static final java.util.List<Point> directions = Arrays.asList(new Point(-1,0), new Point(1,0), new Point(0,1), new Point(0,-1));
    public List<Point> pathfind(byte[][] map, Point start, Point target2) {
        int[][] distances = new int[map.length][map[0].length];

        Queue<Point> evaluate = new LinkedList<Point>();
        evaluate.add(start);
        Point target = null;
        while (!evaluate.isEmpty()) {
            Point p = evaluate.poll();
            if (p.equals(target2) || (target2 == null &&p.y == 0)) {
                target = p;
                break;
            }
            int max = 0;
            for (Point dir:directions) {
                int resX= p.x + dir.x;
                int resY = p.y + dir.y;
                if (resX < 0 || resY < 0 || resX >= distances[0].length || resY >= distances.length) {
                    continue;
                }

                if (max < distances[resY][resX]) {
                    max = distances[resY][resX];
                }
                if (distances[resY][resX] == 0 && (map[resY][resX] == 0 ||map[resY][resX] == -1)) {
                    evaluate.add(new Point(resX, resY));
                }
            }
            distances[p.y][p.x] = max + 1;
        }
        if (target == null) return Collections.emptyList();

        List<Point> route = new LinkedList<Point>();
        while(!target.equals(start)) {
            route.add(target);
            int min = Integer.MAX_VALUE;
            Point minPoint = null;
            for (Point dir:directions) {
                int resX= target.x + dir.x;
                int resY = target.y + dir.y;
                if (resX < 0 || resY < 0 || resX >= distances[0].length || resY >= distances.length) {
                    continue;
                }

                if (min > distances[resY][resX] && distances[resY][resX] != 0) {
                    min = distances[resY][resX];
                    minPoint = new Point(resX, resY);
                }
            }
            target = minPoint;
        }
        route.add(start);
        return route;
    }

    @Override
    public void chatReceived(Component chat) {
        if (!FeatureRegistry.SOLVER_BOX.isEnabled()) return;
        if (TextUtils.getVisibleText(chat).toLowerCase().contains("recalc")) {
            if (calcDone) {
                calcReq = true;
                Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.literal("§eDungeons Guide :::: Recalculating Route..."));
            } else {
                calcReq = true;
                Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.literal("§eDungeons Guide :::: Currently Calculating Route..."));
            }
        }
    }

    @Override
    public void drawScreen(RenderHUDEvent event) {
        super.drawScreen(event);
        if (!FeatureRegistry.SOLVER_BOX.isEnabled()) return;
        if (FeatureRegistry.SOLVER_BOX.disableText()) return;
        Font fr = Minecraft.getInstance().font;
        event.context.drawString("Type \"recalc\" in chat to recalculate the solution", 0, 0, 0xFFFFFFFF, false);
    }

    @Override
    public void drawWorld(RenderWorldEvent event) {
        super.drawWorld(event);
        if (!FeatureRegistry.SOLVER_BOX.isEnabled()) return;
        if (bugged) return;
        if (!calcDone) return;
        if (solution == null) return;
        // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
        if (Minecraft.getInstance().player.blockPosition().getY() < 68) {
            if (step < solution.size()) {
                BoxPuzzleSolvingThread.BoxMove boxMove = solution.get(step);
                int fromX = boxMove.x - boxMove.dx;
                int fromY = boxMove.y - boxMove.dy;

                BlockPos pos = poses[fromY][fromX];
                BlockPos pos2 = poses[boxMove.y][boxMove.x];
                BlockPos dir = pos.subtract(pos2);
                dir = new BlockPos(Mth.clamp(dir.getX(), -1, 1), 0, Mth.clamp(dir.getZ(), -1, 1));

                BlockPos highlight = pos2.offset(dir);
                // TODO: 1.8.9's getPosition() floored (x, y + 0.5, z), (x + 0.5, y + 0.5, z + 0.5) for the local player; blockPosition() floors (x, y, z)
                AColor color = FeatureRegistry.SOLVER_BOX.getTargetColor().multiplyAlpha(Mth.clamp(Minecraft.getInstance().player.blockPosition().distSqr(highlight), 100, 255) / 255);
                RenderUtils.highlightBoxAColor(event.container, new AABB(highlight.getX(), highlight.getY(), highlight.getZ(), highlight.getX()+1, highlight.getY() + 1, highlight.getZ() + 1), color, event.partialTicks, false);
            }

            if (pathFound != null) {
                RenderUtils.drawLines(event.container, pathFound, FeatureRegistry.SOLVER_BOX.getLineColor(), (float) FeatureRegistry.SOLVER_BOX.getLineWidth(), event.partialTicks, true);
            }
        } else {
            if (totalPath != null) {
                RenderUtils.drawLines(event.container, totalPath, FeatureRegistry.SOLVER_BOX.getLineColor(), (float) FeatureRegistry.SOLVER_BOX.getLineWidth(), event.partialTicks, false);
            }
            if (totalPushedBlocks != null) {
                for (int i = 0; i < totalPushedBlocks.size(); i++) {
                    BlockPos pos = totalPushedBlocks.get(i);
                    RenderUtils.highlightBoxAColor(event.container, new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX()+1, pos.getY() + 1, pos.getZ() + 1),  FeatureRegistry.SOLVER_BOX.getTargetColor(), event.partialTicks, false);
                    RenderUtils.drawTextAtWorld(event.container, "#"+i, pos.getX()+0.5f, pos.getY() +0.5f, pos.getZ() + 0.5f, i != step ?
                            RenderUtils.getColorAt(pos.getX(), pos.getY(), pos.getZ(), FeatureRegistry.SOLVER_BOX.getTextColor2()) : RenderUtils.getColorAt(pos.getX(), pos.getY(), pos.getZ(), FeatureRegistry.SOLVER_BOX.getTextColor()), 0.1f, false, false, event.partialTicks);
                }
            }
        }

    }

    public static class Generator implements RoomProcessorGenerator<RoomProcessorBoxSolver> {
        @Override
        public RoomProcessorBoxSolver createNew(DungeonRoom dungeonRoom) {
            RoomProcessorBoxSolver defaultRoomProcessor = new RoomProcessorBoxSolver(dungeonRoom);
            return defaultRoomProcessor;
        }
    }



}
