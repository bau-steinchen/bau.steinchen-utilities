package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Armchair with thick cushions and armrests; neighboring seats share the armrest between them.
 * Unlike the other seats it never folds up, and it stands on a foot when placed on top of a block.
 * Armrests are centered on the block's sides, so a shared one is in the same place for both seats.
 * Every seat draws its left armrest, and its right one only if no seat to the right already draws it.
 */
public class PaddedStadiumSeatBlock extends StadiumSeatBlock {
    public static final MapCodec<PaddedStadiumSeatBlock> CODEC = simpleCodec(PaddedStadiumSeatBlock::new);

    /** The right armrest is the left armrest of the seat to the right (as seen by a seated player). */
    public static final BooleanProperty SHARED_ARMREST = BooleanProperty.create("shared_armrest");

    /** How far the player is moved forward because of the thicker backrest, in blocks. */
    private static final double EXTRA_BACKREST_DEPTH = 1.0 / 16.0;

    // Hit boxes, defined for a seat facing north. Only the half of an armrest inside the block is included.
    private static final Map<Direction, VoxelShape> SEAT_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> SEAT_WITH_FOOT_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape seat = Shapes.or(
                    box(facing, 1, 4, 0, 15, 8, 12),         // seat cushion
                    box(facing, 1, 4, 12, 15, 21, 16),       // backrest
                    box(facing, 0, 4, 5, 1, 11, 16),         // left side panel
                    box(facing, 0, 11, 1, 1.5, 13, 15),      // left armrest
                    box(facing, 15, 4, 5, 16, 11, 16),       // right side panel
                    box(facing, 14.5, 11, 1, 16, 13, 15));   // right armrest
            SEAT_SHAPES.put(facing, seat);
            SEAT_WITH_FOOT_SHAPES.put(facing, Shapes.or(seat,
                    box(facing, 3, 0, 3, 13, 1, 13),         // base plate
                    box(facing, 5, 1, 5, 11, 4, 11)));       // column
        }
    }

    public PaddedStadiumSeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SHARED_ARMREST, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SHARED_ARMREST);
    }

    @Override
    protected VoxelShape computeShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(FLOOR) ? seatWithFootShape(facing) : SEAT_SHAPES.get(facing);
    }

    protected static VoxelShape seatWithFootShape(Direction facing) {
        return SEAT_WITH_FOOT_SHAPES.get(facing);
    }

    @Override
    protected double yOffset(BlockState state) {
        // Floor seats are not lowered: the foot carries them at the height of a wall seat.
        return isUpperHalf(state) ? 0.5 : 0.0;
    }

    @Override
    public void setUnfolded(Level level, BlockPos pos, BlockState state, boolean unfolded) {
        // Always open.
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withSharedArmrest(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == rightSide(state)
                ? state.setValue(SHARED_ARMREST, sharesArmrest(state, neighborState))
                : state;
    }

    /** Sets SHARED_ARMREST depending on the block to the right of the given position. */
    protected BlockState withSharedArmrest(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState rightNeighbor = level.getBlockState(pos.relative(rightSide(state)));
        return state.setValue(SHARED_ARMREST, sharesArmrest(state, rightNeighbor));
    }

    private static Direction rightSide(BlockState state) {
        return state.getValue(FACING).getClockWise();
    }

    /** Only seats in one row share an armrest: same direction and same height. */
    private boolean sharesArmrest(BlockState state, BlockState neighbor) {
        return neighbor.is(this)
                && neighbor.getValue(FACING) == state.getValue(FACING)
                && neighbor.getValue(HALF) == state.getValue(HALF);
    }

    @Override
    protected Vec3 seatPosition(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return super.seatPosition(state, pos).add(
                facing.getStepX() * EXTRA_BACKREST_DEPTH,
                0.0,
                facing.getStepZ() * EXTRA_BACKREST_DEPTH);
    }
}
