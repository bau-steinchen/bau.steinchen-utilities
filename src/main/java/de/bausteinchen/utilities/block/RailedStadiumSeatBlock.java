package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stadium seat with a railing behind the backrest.
 * The seat itself can still be walked through, but the railing collides like a fence (1.5 blocks high).
 * The railing is the same height for floor seats, which are lowered (see {@link StadiumSeatBlock}).
 */
public class RailedStadiumSeatBlock extends StadiumSeatBlock {
    public static final MapCodec<RailedStadiumSeatBlock> CODEC = simpleCodec(RailedStadiumSeatBlock::new);

    // Shapes, defined for a seat facing north (wall on the south side).
    private static final Map<Direction, VoxelShape> RAILING_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> RAILING_COLLISION_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> FLOOR_RAILING_COLLISION_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            RAILING_SHAPES.put(facing, Shapes.or(
                    box(facing, 1, 10, 14, 3, 24, 16),    // left post
                    box(facing, 13, 10, 14, 15, 24, 16),  // right post
                    box(facing, 1, 22, 14, 15, 24, 16))); // top bar
            RAILING_COLLISION_SHAPES.put(facing, box(facing, 0, 0, 14, 16, 24, 16));
            // Floor seats are lowered by 6 px; the taller box keeps the railing 1.5 blocks high.
            FLOOR_RAILING_COLLISION_SHAPES.put(facing, box(facing, 0, 0, 14, 16, 30, 16));
        }
    }

    private final Map<BlockState, VoxelShape> collisionShapes;

    public RailedStadiumSeatBlock(Properties properties) {
        super(properties);
        collisionShapes = precompute(state -> (state.getValue(FLOOR)
                ? FLOOR_RAILING_COLLISION_SHAPES
                : RAILING_COLLISION_SHAPES).get(state.getValue(FACING)));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape computeShape(BlockState state) {
        return Shapes.or(super.computeShape(state), RAILING_SHAPES.get(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return collisionShapes.get(state);
    }
}
