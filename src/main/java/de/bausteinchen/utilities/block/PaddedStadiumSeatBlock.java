package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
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
 * Stadium seat with thick cushions and armrests; neighboring seats share the armrest between them.
 * Armrests are centered on the block's sides, so a shared one is in the same place for both seats.
 * Every seat draws its left armrest, and its right one only if no seat to the right already draws it.
 */
public class PaddedStadiumSeatBlock extends StadiumSeatBlock {
    public static final MapCodec<PaddedStadiumSeatBlock> CODEC = simpleCodec(PaddedStadiumSeatBlock::new);

    /** The right armrest is the left armrest of the seat to the right (as seen by a seated player). */
    public static final BooleanProperty SHARED_ARMREST = BooleanProperty.create("shared_armrest");

    /**
     * How much higher the player sits than on the plain seat, in blocks. More than this would move
     * the seat entity of an upper half seat into the block above, where it no longer finds its seat.
     */
    private static final double EXTRA_SEAT_HEIGHT = 1.0 / 16.0;

    /** How far the player is moved forward because of the thicker backrest, in blocks. */
    private static final double EXTRA_BACKREST_DEPTH = 1.0 / 16.0;

    // Hit boxes, defined for a seat facing north. Only the half of an armrest inside the block is included.
    private static final Map<Direction, VoxelShape> FOLDED_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> UNFOLDED_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape frame = Shapes.or(
                    box(facing, 1, 5, 12, 15, 18, 16),    // backrest
                    box(facing, 0, 4, 6, 1, 13, 16),      // left side panel
                    box(facing, 0, 13, 2, 1, 15, 13),     // left armrest
                    box(facing, 15, 4, 6, 16, 13, 16),    // right side panel
                    box(facing, 15, 13, 2, 16, 15, 13));  // right armrest
            FOLDED_SHAPES.put(facing, Shapes.or(frame, box(facing, 1, 4, 8, 15, 15, 12)));
            UNFOLDED_SHAPES.put(facing, Shapes.or(frame, box(facing, 1, 5, 1, 15, 9, 12)));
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
        return (state.getValue(UNFOLDED) ? UNFOLDED_SHAPES : FOLDED_SHAPES).get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        BlockPos rightPos = context.getClickedPos().relative(rightSide(state));
        return state.setValue(SHARED_ARMREST, sharesArmrest(state, context.getLevel().getBlockState(rightPos)));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == rightSide(state)
                ? state.setValue(SHARED_ARMREST, sharesArmrest(state, neighborState))
                : state;
    }

    private static Direction rightSide(BlockState state) {
        return state.getValue(FACING).getClockWise();
    }

    /** Only seats in one row share an armrest: same direction and same height. */
    private boolean sharesArmrest(BlockState state, BlockState neighbor) {
        return neighbor.is(this)
                && neighbor.getValue(FACING) == state.getValue(FACING)
                && neighbor.getValue(HALF) == state.getValue(HALF)
                && neighbor.getValue(FLOOR) == state.getValue(FLOOR);
    }

    @Override
    protected Vec3 seatPosition(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return super.seatPosition(state, pos).add(
                facing.getStepX() * EXTRA_BACKREST_DEPTH,
                EXTRA_SEAT_HEIGHT,
                facing.getStepZ() * EXTRA_BACKREST_DEPTH);
    }
}
