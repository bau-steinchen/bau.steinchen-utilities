package de.bausteinchen.utilities.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a part that takes the texture of the full block it is right-clicked with. */
public interface CopycatBlock extends EntityBlock {
    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CopycatBlockEntity(pos, state);
    }

    /** Uses the held block as the new texture; returns false if it is not usable or already shown. */
    static boolean applyMaterial(ItemStack stack, Level level, BlockPos pos, Player player) {
        BlockState material = materialOf(stack, level, pos);
        if (material == null || !(level.getBlockEntity(pos) instanceof CopycatBlockEntity copycat)
                || material.equals(copycat.getMaterial())) {
            return false;
        }
        if (!level.isClientSide) {
            dropMaterial(level, pos);
            copycat.setMaterial(material);
            level.playSound(null, pos, material.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return true;
    }

    /** Gives back the block that was used as texture. */
    static void dropMaterial(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof CopycatBlockEntity copycat && copycat.getMaterial() != null) {
            Block.popResource(level, pos, new ItemStack(copycat.getMaterial().getBlock()));
        }
    }

    /** The block an item would give the copycat, or null if it is not a plain full block. */
    @Nullable
    private static BlockState materialOf(ItemStack stack, Level level, BlockPos pos) {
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
}
