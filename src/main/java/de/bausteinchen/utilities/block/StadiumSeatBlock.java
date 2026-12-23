package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import de.bausteinchen.utilities.Registration;
import de.bausteinchen.utilities.entity.SeatEntity;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Folding stadium seat that is mounted on the side of a block.
 * It is folded up by default, has no collision and unfolds while a player sits on it.
 * FACING is the direction a seated player looks at; the wall is behind the seat.
 * HALF TOP raises the seat by half a block, chosen by where the player aims when placing it.
 * COLOR tints the plastic parts and is changed with dyes.
 * FLOOR stands the seat on top of a block instead of mounting it on a wall.
 * Seats need no support: they stay when the block they were placed on is removed or replaced.
 */
public class StadiumSeatBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StadiumSeatBlock> CODEC = simpleCodec(StadiumSeatBlock::new);
    public static final BooleanProperty UNFOLDED = BooleanProperty.create("unfolded");

    /** Upper half: the seat is raised by half a block, for flatter stands built from slabs. */
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    /** Placed on top of a block instead of on a wall: the seat is lowered so it rests on the block's top edge. */
    public static final BooleanProperty FLOOR = BooleanProperty.create("floor");

    /** Color of the plastic parts; changed by right-clicking the seat with a dye. */
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    /** How far a floor seat is lowered, in blocks: the seat surface ends up on the block's top edge. */
    private static final double FLOOR_DROP = 6.0 / 16.0;

    /** Height of the seat surface above the block's bottom for a wall seat on the lower half, in blocks. */
    private static final double SEAT_SURFACE = 8.0 / 16.0;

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

    /** Everything from the block's bottom up to the 2 block model limit; used to cut off parts below the block. */
    private static final VoxelShape ABOVE_BOTTOM = Block.box(0, 0, 0, 16, 32, 16);

    private final Map<BlockState, VoxelShape> shapes;

    public StadiumSeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(UNFOLDED, false)
                .setValue(HALF, Half.BOTTOM)
                .setValue(FLOOR, false)
                .setValue(COLOR, DyeColor.YELLOW));
        shapes = precompute(this::computeShape);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UNFOLDED, HALF, FLOOR, COLOR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    /** Hit box of a wall seat on the lower half; {@link #precompute} moves it for the other placements. */
    protected VoxelShape computeShape(BlockState state) {
        return (state.getValue(UNFOLDED) ? UNFOLDED_SHAPES : FOLDED_SHAPES).get(state.getValue(FACING));
    }

    /**
     * Computes a shape for every state: raised by half a block for the upper half,
     * lowered for floor seats and cut off at the block's bottom (the parts below are only visual).
     */
    protected Map<BlockState, VoxelShape> precompute(Function<BlockState, VoxelShape> lowerHalfShape) {
        Map<BlockState, VoxelShape> result = new HashMap<>();
        for (BlockState state : stateDefinition.getPossibleStates()) {
            VoxelShape shape = lowerHalfShape.apply(state).move(0.0, yOffset(state), 0.0);
            result.put(state, Shapes.join(shape, ABOVE_BOTTOM, BooleanOp.AND));
        }
        return result;
    }

    /** Vertical offset of a state's model compared to a wall seat on the lower half, in blocks. */
    private static double yOffset(BlockState state) {
        if (state.getValue(FLOOR)) {
            return -FLOOR_DROP;
        }
        return isUpperHalf(state) ? 0.5 : 0.0;
    }

    public static boolean isUpperHalf(BlockState state) {
        return state.getValue(HALF) == Half.TOP;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // A dye in the off hand colors the seat right away (it is used up in setPlacedBy).
        DyeColor dyeColor = offhandDyeColor(context.getPlayer(), context.getHand());
        BlockState colored = defaultBlockState().setValue(COLOR, dyeColor != null ? dyeColor : DyeColor.YELLOW);
        // Clicking the top of a block stands the seat on it, facing the player.
        if (context.getClickedFace() == Direction.UP) {
            return colored
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(FLOOR, true);
        }
        // Aiming at the upper half of the wall places the seat half a block higher, like slabs.
        double hitY = context.getClickLocation().y - context.getClickedPos().getY();
        Half half = hitY > 0.5 ? Half.TOP : Half.BOTTOM;
        // The seat's back goes against the clicked side, so it faces away from it.
        // Clicking the bottom of a block uses the player's direction instead.
        Direction clickedFace = context.getClickedFace();
        Direction facing = clickedFace.getAxis().isHorizontal()
                ? clickedFace
                : context.getHorizontalDirection().getOpposite();
        return colored
                .setValue(FACING, facing)
                .setValue(HALF, half);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && offhandDyeColor(player, InteractionHand.MAIN_HAND) != null) {
            player.getOffhandItem().consume(1, player);
        }
    }

    /**
     * Color of the dye in the player's off hand when the seat is placed from the main hand,
     * or null if there is none. Yellow dye is ignored since seats are yellow anyway.
     */
    @Nullable
    private static DyeColor offhandDyeColor(@Nullable Player player, InteractionHand placingHand) {
        if (player == null || placingHand != InteractionHand.MAIN_HAND) {
            return null;
        }
        if (player.getOffhandItem().getItem() instanceof DyeItem dye && dye.getDyeColor() != DyeColor.YELLOW) {
            return dye.getDyeColor();
        }
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof DyeItem dye) || state.getValue(COLOR) == dye.getDyeColor()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(COLOR, dye.getDyeColor()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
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
        seat.setPos(seatPosition(state, pos));
        seat.setYRot(facing.toYRot());
        level.addFreshEntity(seat);

        player.startRiding(seat);
        player.setYRot(facing.toYRot());
        player.setYHeadRot(facing.toYRot());
        setUnfolded(level, pos, state, true);
        return InteractionResult.CONSUME;
    }

    /** Where the seat entity is spawned when a player sits down. */
    protected Vec3 seatPosition(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return new Vec3(
                pos.getX() + 0.5 - facing.getStepX() * SIT_OFFSET_TO_WALL,
                pos.getY() + SEAT_SURFACE + yOffset(state) - SeatEntity.SEAT_HEIGHT,
                pos.getZ() + 0.5 - facing.getStepZ() * SIT_OFFSET_TO_WALL);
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
