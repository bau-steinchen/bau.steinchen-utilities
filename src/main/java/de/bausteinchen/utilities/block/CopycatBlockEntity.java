package de.bausteinchen.utilities.block;

import de.bausteinchen.utilities.Registration;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Stores the block whose texture a copycat block shows ("material"), and syncs it to clients. */
public class CopycatBlockEntity extends BlockEntity {
    public static final ModelProperty<BlockState> MATERIAL = new ModelProperty<>();
    private static final String MATERIAL_TAG = "material";

    @Nullable
    private BlockState material;

    public CopycatBlockEntity(BlockPos pos, BlockState state) {
        super(Registration.COPYCAT_BLOCK_ENTITY.get(), pos, state);
    }

    @Nullable
    public BlockState getMaterial() {
        return material;
    }

    public void setMaterial(@Nullable BlockState material) {
        this.material = material;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (material != null) {
            tag.put(MATERIAL_TAG, NbtUtils.writeBlockState(material));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        material = tag.contains(MATERIAL_TAG)
                ? NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound(MATERIAL_TAG))
                : null;
        // On the client the chunk has to be drawn again with the new texture.
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public ModelData getModelData() {
        return material == null ? ModelData.EMPTY : ModelData.builder().with(MATERIAL, material).build();
    }
}
