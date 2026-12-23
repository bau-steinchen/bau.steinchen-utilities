package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import de.bausteinchen.utilities.entity.SeatEntity;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A stair step with a folding seat on it, for building stands.
 * The step is a copycat: right-click it with a full block to give it that block's texture.
 * The seat is centered in the block with its surface on the upper half; the backrest leans on the step's riser.
 * FACING is the direction a seated player looks at (towards the placing player).
 */
public class StadiumStepSeatBlock extends StadiumSeatBlock implements EntityBlock {
    public static final MapCodec<StadiumStepSeatBlock> CODEC = simpleCodec(StadiumStepSeatBlock::new);

    /** Height of the unfolded seat surface, in blocks. */
    private static final double SEAT_SURFACE = 12.0 / 16.0;

    // Shapes, defined for a step facing north (riser on the south side).
    private static final Map<Direction, VoxelShape> STEP_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> FOLDED_SEAT_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> UNFOLDED_SEAT_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            STEP_SHAPES.put(facing, Shapes.or(
                    box(facing, 0, 0, 0, 16, 8, 16),     // lower step
                    box(facing, 0, 8, 12, 16, 16, 16))); // riser
            VoxelShape frame = Shapes.or(
                    box(facing, 1, 9, 10, 15, 20, 12),   // backrest
                    box(facing, 0, 8, 6, 1, 13, 12),     // left hinge bracket
                    box(facing, 15, 8, 6, 16, 13, 12));  // right hinge bracket
            FOLDED_SEAT_SHAPES.put(facing, Shapes.or(frame, box(facing, 1, 8, 8, 15, 18, 10)));
            UNFOLDED_SEAT_SHAPES.put(facing, Shapes.or(frame, box(facing, 1, 10, 0, 15, 12, 10)));
        }
    }

    public StadiumStepSeatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape computeShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        VoxelShape seat = (state.getValue(UNFOLDED) ? UNFOLDED_SEAT_SHAPES : FOLDED_SEAT_SHAPES).get(facing);
        return Shapes.or(STEP_SHAPES.get(facing), seat);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        // Only the step is solid; the seat can be walked through like the other seats.
        return STEP_SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Keeps the dye color from the off hand; the step always stands on the bottom of the block.
        BlockState state = super.getStateForPlacement(context);
        return state
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, Half.BOTTOM)
                .setValue(FLOOR, false);
    }

    @Override
    protected Vec3 seatPosition(BlockState state, BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + SEAT_SURFACE - SeatEntity.SEAT_HEIGHT, pos.getZ() + 0.5);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockState material = materialOf(stack, level, pos);
        if (material == null || !(level.getBlockEntity(pos) instanceof CopycatBlockEntity copycat)
                || material.equals(copycat.getMaterial())) {
            // Not a usable block: dyes and sitting are handled as for the other seats.
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (!level.isClientSide) {
            dropMaterial(level, pos, copycat);
            copycat.setMaterial(material);
            level.playSound(null, pos, material.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The block an item would give the step, or null if it is not a plain full block. */
    @Nullable
    private BlockState materialOf(ItemStack stack, Level level, BlockPos pos) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return null;
        }
        Block block = blockItem.getBlock();
        BlockState material = block.defaultBlockState();
        if (block instanceof EntityBlock || !material.isCollisionShapeFullBlock(level, pos)) {
            return null;
        }
        return material;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CopycatBlockEntity copycat) {
            dropMaterial(level, pos, copycat);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Gives back the block that was used as texture. */
    private static void dropMaterial(Level level, BlockPos pos, CopycatBlockEntity copycat) {
        BlockState material = copycat.getMaterial();
        if (material != null) {
            popResource(level, pos, new ItemStack(material.getBlock()));
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CopycatBlockEntity(pos, state);
    }
}
