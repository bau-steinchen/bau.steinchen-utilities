package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Padded seat standing on a slab, half a block higher than the plain one: its seat surface is level
 * with the top of the block. The slab is a copycat, see {@link CopycatBlock}.
 */
public class PaddedStadiumSlabSeatBlock extends PaddedStadiumSeatBlock implements CopycatBlock {
    public static final MapCodec<PaddedStadiumSlabSeatBlock> CODEC = simpleCodec(PaddedStadiumSlabSeatBlock::new);

    private static final VoxelShape SLAB_SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    /** Height of the slab the seat stands on, in blocks. */
    private static final double SLAB_HEIGHT = 0.5;

    public PaddedStadiumSlabSeatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape computeShape(BlockState state) {
        // The result is raised by yOffset, so the slab starts below the seat.
        return Shapes.or(seatWithFootShape(state.getValue(FACING)), SLAB_SHAPE.move(0.0, -SLAB_HEIGHT, 0.0));
    }

    @Override
    protected double yOffset(BlockState state) {
        return SLAB_HEIGHT;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        // Only the slab is solid; the seat can be walked through like the other seats.
        return SLAB_SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Keeps the dye color from the off hand; the slab always lies on the bottom of the block.
        BlockState state = super.getStateForPlacement(context)
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, Half.BOTTOM)
                .setValue(FLOOR, false);
        return withSharedArmrest(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        return CopycatBlock.applyMaterial(stack, level, pos, player)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            CopycatBlock.dropMaterial(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
