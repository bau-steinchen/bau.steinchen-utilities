package de.bausteinchen.utilities.block;

import com.mojang.serialization.MapCodec;
import de.bausteinchen.utilities.Registration;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lamp panel that lights up a large area in front of it.
 * Minecraft limits light to level 15, so {@link StadiumFloodlightBlockEntity} extends the reach
 * with invisible light sources. FACING is the direction the lamps shine in.
 */
public class StadiumFloodlightBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<StadiumFloodlightBlock> CODEC = simpleCodec(StadiumFloodlightBlock::new);

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
            Direction.NORTH, Shapes.or(Block.box(0, 0, 6, 16, 16, 10), Block.box(6, 6, 10, 10, 10, 16)),
            Direction.SOUTH, Shapes.or(Block.box(0, 0, 6, 16, 16, 10), Block.box(6, 6, 0, 10, 10, 6)),
            Direction.EAST, Shapes.or(Block.box(6, 0, 0, 10, 16, 16), Block.box(0, 6, 6, 6, 10, 10)),
            Direction.WEST, Shapes.or(Block.box(6, 0, 0, 10, 16, 16), Block.box(10, 6, 6, 16, 10, 10))));

    public StadiumFloodlightBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // On a wall the lamps point away from it, otherwise towards the player.
        Direction clickedFace = context.getClickedFace();
        return defaultBlockState().setValue(FACING, clickedFace.getAxis().isHorizontal()
                ? clickedFace
                : context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof StadiumFloodlightBlockEntity floodlight) {
            floodlight.removeLights();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StadiumFloodlightBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide || type != Registration.STADIUM_FLOODLIGHT_BLOCK_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ((StadiumFloodlightBlockEntity) blockEntity).tick();
    }
}
