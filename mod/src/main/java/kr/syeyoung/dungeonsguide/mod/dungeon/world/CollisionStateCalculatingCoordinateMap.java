package kr.syeyoung.dungeonsguide.mod.dungeon.world;

import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.DungeonRoom;
import kr.syeyoung.dungeonsguide.mod.dungeon.roomfinder.RoomBounds;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.world.level.block.Block;
import kr.syeyoung.dungeonsguide.mod.dungeon.data.LegacyBlock;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.awt.*;
import java.util.HashSet;
import java.util.Set;

public class CollisionStateCalculatingCoordinateMap implements ICoordinateMap<CollisionStateCalculatingCoordinateMap.CollisionState> {
    private ICoordinateMap<BlockState> map;
    private InstaBreakFactorCalculatingCoordinateMap instaBreakCalc;

    @Getter
    private int minX, minY, minZ, maxX, maxY, maxZ, lenX, lenY, lenZ;

    private BlockAndTintGetter world;

    private Set<BlockPos> poses;
    private RoomBounds roomBounds;
    public CollisionStateCalculatingCoordinateMap(ICoordinateMap<BlockState> map, Set<BlockPos> poses, InstaBreakFactorCalculatingCoordinateMap instaBreakCalc, RoomBounds roomBounds) {
        this.map = map;
        this.world = new CoordinateMapWorld(map).asVanilla();

        this.minX = roomBounds.getMinX() * 2 + 2;
        this.minY = 0;
        this.minZ = roomBounds.getMinZ() * 2 + 2;
        this.maxX = roomBounds.getMaxX() * 2 + 2;
        this.maxY = 256 * 2;
        this.maxZ = roomBounds.getMaxZ() * 2 + 2;

        this.lenX = maxX - minX;
        this.lenY = maxY - minY;
        this.lenZ = maxZ - minZ;

        this.poses = poses;
        this.instaBreakCalc = instaBreakCalc;
        this.roomBounds = roomBounds;
    }

    private static boolean canCollideCheck(BlockState state) {
        if (!state.getFluidState().isEmpty()) return state.getFluidState().isSource();
        return !state.isAir();
    }

    private static final float playerWidth = 0.25f;
    @Override
    public CollisionState getBlock(int x, int y, int z) {
        if (!roomBounds.canAccessRelative( (x - minX + 2) / 2, (z - minZ + 2) / 2)) return CollisionStateCalculatingCoordinateMap.CollisionState.BLOCKED;
        // TODO: use isInScope to determine.

        float wX = x / 2.0f, wY = y / 2.0f, wZ = z / 2.0f;

        AABB bb = new AABB(wX - playerWidth, wY+0.06251, wZ - playerWidth,
                        wX + playerWidth, wY +0.06251 + 1.8, wZ + playerWidth);
        AABB pearlTest = new AABB(
                wX - 0.5, wY - 0.5, wZ - 0.5, wX + 0.5, wY + 0.5, wZ+0.5
        );

        int minX = Mth.floor(bb.minX);
        int maxX = Mth.floor(bb.maxX + 1.0D);
        int minY = Mth.floor(bb.minY);
        int maxY = Mth.floor(bb.maxY + 1.0D);
        int minZ = Mth.floor(bb.minZ);
        int maxZ = Mth.floor(bb.maxZ + 1.0D);

        AABB testBox = bb.move(0, -0.5, 0);
        BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
        int[] at = new int[3];
        boolean[] found = new boolean[3];
        Shapes.DoubleLineConsumer boxTest = (x1, y1, z1, x2, y2, z2) -> {
            double bMinX = x1 + at[0], bMinY = y1 + at[1], bMinZ = z1 + at[2];
            double bMaxX = x2 + at[0], bMaxY = y2 + at[1], bMaxZ = z2 + at[2];
            if (testBox.intersects(bMinX, bMinY, bMinZ, bMaxX, bMaxY, bMaxZ)) {
                found[2] = true;
                if (bMaxY <= bb.minY) found[0] = true;
            }
            if (bb.intersects(bMinX, bMinY, bMinZ, bMaxX, bMaxY, bMaxZ)) found[1] = true;
        };

//        boolean
        boolean stairs = false;
        boolean superboom = false;
        boolean foundstairat = false;
        boolean slabTop = false;
        boolean isOnGround = false;
        boolean blocked = false;
        int notstonkable = 0;
        for (int k1 = minX; k1 < maxX; ++k1) {
            for (int l1 = minZ; l1 < maxZ; ++l1) {
                label: for (int i2 = minY-1; i2 < maxY; ++i2) {
                    blockPos.set(k1, i2, l1);


                    BlockState state = map.getBlock(k1, i2, l1);
                    Block block = state.getBlock();
                    VoxelShape shape = state.getCollisionShape(world, blockPos);
                    found[0] = false;
                    found[1] = false;
                    at[0] = k1; at[1] = i2; at[2] = l1;
                    if (shape == Shapes.block()) boxTest.consume(0, 0, 0, 1, 1, 1);
                    else if (!shape.isEmpty()) shape.forAllBoxes(boxTest);

                    if (found[0]) isOnGround = true;

                    if (found[1]) {
                        // collision!!

                        if (poses.contains(blockPos)) {
                            superboom = true;
                            continue label;
                        }
                        blocked = true;

                        int breakFactor = instaBreakCalc.getBlock(k1, i2, l1).getFactor();
                        if (breakFactor > 0) {
                            if (i2 == maxY - 1 && (!LegacyBlock.IRON_BARS.is(state) && !(state.getBlock() instanceof FenceBlock)) && !(state.getBlock() instanceof AbstractSkullBlock)) {
                                // head level no break
                                notstonkable = 99;
                            } else {
                                notstonkable+= breakFactor;
                            }
                            if (LegacyBlock.BEDROCK.is(state)) {
                                notstonkable = 99;
                            }
                        }

                    }
                    if (block instanceof StairBlock && i2 != minY - 1) {
                        stairs = true;
                    }
                    if (block instanceof StairBlock && i2 == minY) {
                        foundstairat = true;
                        slabTop = state.getValue(StairBlock.HALF) == Half.TOP;
                    }
                }
            }
        }

        // weirdest thing ever check.
        if (!blocked && (x%2 == 0) != (z%2 == 0) && y %2 == 0 && isOnGround) {
            boolean stairFloor = false;
            boolean elligible = false;
            label: for (int k1 = minX; k1 < maxX; ++k1) {
                for (int l1 = minZ; l1 < maxZ; ++l1) {
                    blockPos.set(k1, minY - 1, l1);

                    BlockState state = map.getBlock(k1, minY - 1, l1);
                    Block block = state.getBlock();

                    VoxelShape floorShape = state.getCollisionShape(world, blockPos);
                    found[2] = false;
                    at[0] = k1; at[1] = minY - 1; at[2] = l1;
                    if (floorShape == Shapes.block()) boxTest.consume(0, 0, 0, 1, 1, 1);
                    else if (!floorShape.isEmpty()) floorShape.forAllBoxes(boxTest);

                    if (found[2]) {
                        elligible = true;
                    } else if (block instanceof StairBlock) {
                        stairFloor = true;
                    }


                    blockPos.set(k1, minY, l1);

                    state = map.getBlock(k1, minY, l1);
                    block = state.getBlock();

                    if (canCollideCheck(state)) {
                        elligible = false;
                        break label;
                    }
                }
            }
            if (elligible && stairFloor) {
                return CollisionStateCalculatingCoordinateMap.CollisionState.ENDERCHEST;
            }
        }

        if (!blocked) { // I'm on ground
            if (superboom) {
                if (isOnGround) {
                    return CollisionStateCalculatingCoordinateMap.CollisionState.SUPERBOOMABLE_GROUND;
                } else {
                    return CollisionStateCalculatingCoordinateMap.CollisionState.SUPERBOOMABLE_AIR;
                }
            }
            if (stairs && isOnGround) {
                return CollisionStateCalculatingCoordinateMap.CollisionState.STAIR;
            }

            if (isOnGround) {
                return CollisionStateCalculatingCoordinateMap.CollisionState.ONGROUND;
            } else {
                return CollisionStateCalculatingCoordinateMap.CollisionState.ONAIR;
            }
        } else {


            // from here, blocked = true.
            if (notstonkable > 2) {
                if (!isOnGround) {
                    return CollisionStateCalculatingCoordinateMap.CollisionState.BLOCKED;
                } else {
                    return CollisionStateCalculatingCoordinateMap.CollisionState.BLOCKED_GROUND;
                }
            }

            if (!isOnGround) {
                return CollisionStateCalculatingCoordinateMap.CollisionState.STONKING_AIR;
            } else {
                return CollisionStateCalculatingCoordinateMap.CollisionState.STONKING;
            }
        }
    }

    @Override
    public boolean isInScope(int x, int y, int z) {
        return !(x < minX || z < minZ || x >= maxX || z >= maxZ || y < minY || y+4 >= maxY);
    }

    @AllArgsConstructor
    @Getter
    public enum CollisionState {
        UNCACHED(false, false, false, false, null),
        ONAIR(true, false, false, false, new Color(0x3300FF00, true)),
        ONGROUND(true, false, false, true, new Color(0x33007700, true)),
        SUPERBOOMABLE_GROUND(true, false, false, true, new Color(0x33007777, true)),
        SUPERBOOMABLE_AIR(true, false, false, false, new Color(0x3300FFFF, true)),
        STAIR(true, true, false, true, new Color(0x33FFFF00, true)), // can't enter stonking while flying, I tried, it's so hard.
        ENDERCHEST(true, true, false, true, new Color(0x33FFFF00, true)),
        STONKING(true, true, true, true, new Color(0x33000077, true)),
        STONKING_AIR(true, true, true, false, new Color(0x330000FF, true)),
        BLOCKED(false, true, true, false, new Color(0x33FF0000, true)),
        BLOCKED_GROUND(false, true, true, true, new Color(0x33FF0000, true));


        private boolean canGo;
        private boolean isClip;
        private boolean blocked;
        private boolean onGround;
        private Color color;

        public static final int BITS = (int) Math.ceil(Math.log(CollisionState.values().length) / Math.log(2));
        public static final CollisionState[] VALUES = CollisionState.values();
    }
}
