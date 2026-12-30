package de.bausteinchen.utilities.entity;

import de.bausteinchen.utilities.block.StadiumSeatBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Invisible entity a player rides while sitting on a seat block.
 * It removes itself (and folds the seat back up) as soon as nobody sits on it
 * or the seat block is gone.
 */
public class SeatEntity extends Entity {
    /**
     * Height of the rider's attachment point above this entity, in blocks.
     * Kept small so the entity itself stays inside the seat block even for lowered floor seats.
     */
    public static final double SEAT_HEIGHT = 2.0 / 16.0;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        BlockState state = level().getBlockState(blockPosition());
        StadiumSeatBlock seat = state.getBlock() instanceof StadiumSeatBlock block ? block : null;
        if (getPassengers().isEmpty() || seat == null) {
            if (seat != null) {
                seat.setUnfolded(level(), blockPosition(), state, false);
            }
            discard();
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, SEAT_HEIGHT, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this, serverEntity);
    }
}
