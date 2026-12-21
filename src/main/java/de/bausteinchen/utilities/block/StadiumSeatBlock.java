package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import de.bausteinchen.utilities.Registration;
import de.bausteinchen.utilities.entity.SeatEntity;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Folding stadium seat that is mounted on the side of a block.
 * It is folded up by default, has no collision and unfolds while a player sits on it.
 * FACING is the direction a seated player looks at; the wall is behind the seat.
 * HALF TOP raises the seat by half a block, chosen by where the player aims when placing it.
 * FLOOR stands the seat on top of a block (on two feet) instead of mounting it on a wall.
 */
public class StadiumSeatBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StadiumSeatBlock> CODEC = simpleCodec(StadiumSeatBlock::new);
    public static final BooleanProperty UNFOLDED = BooleanProperty.create("unfolded");

    /** Upper half: the seat is raised by half a block, for flatter stands built from slabs. */
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    /** Placed on top of a block instead of on a wall: the seat stands on two feet. */
    public static final BooleanProperty FLOOR = BooleanProperty.create("floor");

    /** How far the sitting player is moved from the block center towards the wall. */
    private static final double SIT_OFFSET_TO_WALL = 0.15;

    // Hit boxes, defined for a seat facing north (wall on the south side) on the lower half.
    private static final Map<Direction, VoxelShape> FOLDED_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> UNFOLDED_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape frame = Shapes.or(
                    box(facing, 1, 5, 14, 15, 16, 16),   // backrest
                    box(facing, 0, 4, 10, 1, 9, 16),     // left hinge bracket
                    box(facing, 15, 4, 10, 16, 9, 16));  // right hinge bracket
            FOLDED_SHAPES.put(facing, Shapes.or(frame, box(facing, 1, 4, 12, 15, 14, 14)));
            UNFOLDED_SHAPES.put(facing, Shapes.or(frame, box(facing, 1, 6, 2, 15, 8, 14)));
        }
    }

    private static final Map<Direction, VoxelShape> FEET_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            FEET_SHAPES.put(facing, Shapes.or(
                    box(facing, 0, 0, 11, 1, 4, 15),    // left foot
                    box(facing, 15, 0, 11, 16, 4, 15)));  // right foot
        }
    }

    private final Map<BlockState, VoxelShape> shapes;

    public StadiumSeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(UNFOLDED, false)
                .setValue(HALF, Half.BOTTOM)
                .setValue(FLOOR, false));
        shapes = precompute(this::computeShape);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UNFOLDED, HALF, FLOOR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    /** Hit box of a state on the lower half; {@link #precompute} raises it for the upper half. */
    protected VoxelShape computeShape(BlockState state) {
        VoxelShape shape = (state.getValue(UNFOLDED) ? UNFOLDED_SHAPES : FOLDED_SHAPES).get(state.getValue(FACING));
        return state.getValue(FLOOR) ? Shapes.or(shape, FEET_SHAPES.get(state.getValue(FACING))) : shape;
    }

    /** Computes a shape for every state, moved up by half a block for the upper half. */
    protected Map<BlockState, VoxelShape> precompute(Function<BlockState, VoxelShape> lowerHalfShape) {
        Map<BlockState, VoxelShape> result = new HashMap<>();
        for (BlockState state : stateDefinition.getPossibleStates()) {
            VoxelShape shape = lowerHalfShape.apply(state);
            result.put(state, isUpperHalf(state) ? shape.move(0.0, 0.5, 0.0) : shape);
        }
        return result;
    }

    public static boolean isUpperHalf(BlockState state) {
        return state.getValue(HALF) == Half.TOP;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Clicking the top of a block stands the seat on it, facing the player.
        if (context.getClickedFace() == Direction.UP) {
            BlockState state = defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(FLOOR, true);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                return state;
            }
        }
        // Aiming at the upper half of the wall places the seat half a block higher, like slabs.
        double hitY = context.getClickLocation().y - context.getClickedPos().getY();
        Half half = hitY > 0.5 ? Half.TOP : Half.BOTTOM;
        // Same approach as wall torches: attach to the wall the player looks at.
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState()
                        .setValue(FACING, direction.getOpposite())
                        .setValue(HALF, half);
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction support = supportDirection(state);
        BlockPos supportPos = pos.relative(support);
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, support.getOpposite());
    }

    /** Direction of the block the seat is attached to: the floor below or the wall behind. */
    private static Direction supportDirection(BlockState state) {
        return state.getValue(FLOOR) ? Direction.DOWN : state.getValue(FACING).getOpposite();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == supportDirection(state) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        boolean occupied = !level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty();
        if (occupied || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Direction facing = state.getValue(FACING);
        SeatEntity seat = new SeatEntity(Registration.SEAT.get(), level);
        seat.setPos(
                pos.getX() + 0.5 - facing.getStepX() * SIT_OFFSET_TO_WALL,
                pos.getY() + (isUpperHalf(state) ? 0.5 : 0.0),
                pos.getZ() + 0.5 - facing.getStepZ() * SIT_OFFSET_TO_WALL);
        seat.setYRot(facing.toYRot());
        level.addFreshEntity(seat);

        player.startRiding(seat);
        player.setYRot(facing.toYRot());
        player.setYHeadRot(facing.toYRot());
        setUnfolded(level, pos, state, true);
        return InteractionResult.CONSUME;
    }

    /** Folds the seat up or down and plays a matching sound. */
    public static void setUnfolded(Level level, BlockPos pos, BlockState state, boolean unfolded) {
        if (state.getValue(UNFOLDED) == unfolded) {
            return;
        }
        level.setBlock(pos, state.setValue(UNFOLDED, unfolded), Block.UPDATE_ALL);
        level.playSound(null, pos,
                unfolded ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    /** Creates a box from pixel coordinates given for a north facing seat, rotated to the given facing. */
    protected static VoxelShape box(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }
}
