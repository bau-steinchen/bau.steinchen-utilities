package de.bausteinchen.utilities.block;

import de.bausteinchen.utilities.Registration;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Places invisible light sources along the beam of a floodlight and removes them again.
 * Only air is ever replaced. Every floodlight remembers the sources it placed itself, so floodlights
 * with overlapping beams do not remove each other's light.
 */
public class StadiumFloodlightBlockEntity extends BlockEntity {
    private static final int RANGE = 30;
    /** Distance between two light sources on a ray, in blocks. */
    private static final int SPACING = 6;
    /** Ticks between two checks whether something blocks the beam or a light source is missing. */
    private static final int REFRESH_INTERVAL = 40;
    /** Directions of the rays, in degrees: from straight ahead to steeply down, for low and high masts. */
    private static final int[] PITCHES = {0, 20, 40, 60};
    private static final int[] YAWS = {-30, 0, 30};
    /** Neighbors do not need to know about invisible blocks, so observers are not triggered. */
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String LIGHTS_TAG = "lights";

    /** Light sources placed by this floodlight. */
    private final Set<BlockPos> lights = new HashSet<>();
    private int ticks;

    public StadiumFloodlightBlockEntity(BlockPos pos, BlockState state) {
        super(Registration.STADIUM_FLOODLIGHT_BLOCK_ENTITY.get(), pos, state);
    }

    void tick() {
        if (ticks++ % REFRESH_INTERVAL == 0) {
            refreshLights();
        }
    }

    private void refreshLights() {
        Set<BlockPos> beam = beamPositions();
        boolean changed = lights.removeIf(pos -> {
            if (beam.contains(pos) || !level.isLoaded(pos)) {
                return false;
            }
            removeLight(pos);
            return true;
        });
        for (BlockPos pos : beam) {
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Registration.FLOODLIGHT_BEAM.get().defaultBlockState(), UPDATE_FLAGS);
                changed |= lights.add(pos);
            }
        }
        if (changed) {
            setChanged();
        }
    }

    /** Where light sources belong right now: evenly spaced on each ray until it hits something. */
    private Set<BlockPos> beamPositions() {
        Direction facing = getBlockState().getValue(StadiumFloodlightBlock.FACING);
        // Rays start in front of the lamp, so a mast below it does not block them.
        Vec3 start = Vec3.atCenterOf(worldPosition.relative(facing));
        Set<BlockPos> positions = new HashSet<>();
        for (int pitch : PITCHES) {
            for (int yaw : YAWS) {
                Vec3 direction = Vec3.directionFromRotation(pitch, facing.toYRot() + yaw);
                for (int distance = SPACING; distance <= RANGE; distance += SPACING) {
                    Vec3 from = start.add(direction.scale(distance - SPACING));
                    Vec3 to = start.add(direction.scale(distance));
                    if (isBlocked(from, to)) {
                        break;
                    }
                    positions.add(BlockPos.containing(to));
                }
            }
        }
        return positions;
    }

    /** Glass lets the light through; unloaded chunks count as free so that they are not loaded. */
    private boolean isBlocked(Vec3 from, Vec3 to) {
        return level.isLoaded(BlockPos.containing(from)) && level.isLoaded(BlockPos.containing(to))
                && level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                        CollisionContext.empty())).getType() != HitResult.Type.MISS;
    }

    /** Removes all light sources of this floodlight; called when it is broken. */
    void removeLights() {
        lights.forEach(this::removeLight);
        lights.clear();
    }

    private void removeLight(BlockPos pos) {
        // The light source may have been replaced by another block in the meantime.
        if (level.getBlockState(pos).is(Registration.FLOODLIGHT_BEAM.get())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_FLAGS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray(LIGHTS_TAG, lights.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lights.clear();
        for (long pos : tag.getLongArray(LIGHTS_TAG)) {
            lights.add(BlockPos.of(pos));
        }
    }
}
