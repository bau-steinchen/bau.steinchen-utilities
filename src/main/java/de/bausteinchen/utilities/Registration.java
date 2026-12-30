package de.bausteinchen.utilities;

import de.bausteinchen.utilities.block.CopycatBlockEntity;
import de.bausteinchen.utilities.block.FloodlightBeamBlock;
import de.bausteinchen.utilities.block.PaddedStadiumSeatBlock;
import de.bausteinchen.utilities.block.PaddedStadiumSlabSeatBlock;
import de.bausteinchen.utilities.block.RailedStadiumSeatBlock;
import de.bausteinchen.utilities.block.StadiumFloodlightBlock;
import de.bausteinchen.utilities.block.StadiumFloodlightBlockEntity;
import de.bausteinchen.utilities.block.StadiumSeatBlock;
import de.bausteinchen.utilities.block.StadiumStepSeatBlock;
import de.bausteinchen.utilities.entity.SeatEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All blocks, items and entities of the mod. */
public final class Registration {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BauSteinchenUtilities.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BauSteinchenUtilities.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BauSteinchenUtilities.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, BauSteinchenUtilities.MOD_ID);

    public static final DeferredBlock<StadiumSeatBlock> STADIUM_SEAT = BLOCKS.register("stadium_seat",
            () -> new StadiumSeatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.0F)
                    .sound(SoundType.METAL)
                    .noCollission()));

    public static final DeferredItem<BlockItem> STADIUM_SEAT_ITEM = ITEMS.registerSimpleBlockItem(STADIUM_SEAT);

    /** Seat with a railing behind it; unlike the plain seat the railing has collision. */
    public static final DeferredBlock<RailedStadiumSeatBlock> RAILED_STADIUM_SEAT = BLOCKS.register("railed_stadium_seat",
            () -> new RailedStadiumSeatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> RAILED_STADIUM_SEAT_ITEM =
            ITEMS.registerSimpleBlockItem(RAILED_STADIUM_SEAT);

    /** Seat with thick cushions and armrests that are shared between neighboring seats. */
    public static final DeferredBlock<PaddedStadiumSeatBlock> PADDED_STADIUM_SEAT = BLOCKS.register("padded_stadium_seat",
            () -> new PaddedStadiumSeatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.0F)
                    .sound(SoundType.METAL)
                    .noCollission()));

    public static final DeferredItem<BlockItem> PADDED_STADIUM_SEAT_ITEM =
            ITEMS.registerSimpleBlockItem(PADDED_STADIUM_SEAT);

    /** Stair step with a seat; the step copies the texture of another block. */
    public static final DeferredBlock<StadiumStepSeatBlock> STADIUM_STEP_SEAT = BLOCKS.register("stadium_step_seat",
            () -> new StadiumStepSeatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(1.5F)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> STADIUM_STEP_SEAT_ITEM =
            ITEMS.registerSimpleBlockItem(STADIUM_STEP_SEAT);

    /** Padded seat on a slab; the slab copies the texture of another block. */
    public static final DeferredBlock<PaddedStadiumSlabSeatBlock> PADDED_STADIUM_SLAB_SEAT =
            BLOCKS.register("padded_stadium_slab_seat",
                    () -> new PaddedStadiumSlabSeatBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(1.5F)
                            .sound(SoundType.STONE)
                            .noOcclusion()));

    public static final DeferredItem<BlockItem> PADDED_STADIUM_SLAB_SEAT_ITEM =
            ITEMS.registerSimpleBlockItem(PADDED_STADIUM_SLAB_SEAT);

    @SuppressWarnings("DataFlowIssue") // the data fixer type may be null for mod block entities
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CopycatBlockEntity>> COPYCAT_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("copycat",
                    () -> BlockEntityType.Builder.of(CopycatBlockEntity::new,
                            STADIUM_STEP_SEAT.get(), PADDED_STADIUM_SLAB_SEAT.get()).build(null));

    /** Lamp panel whose light reaches about 30 blocks. */
    public static final DeferredBlock<StadiumFloodlightBlock> STADIUM_FLOODLIGHT = BLOCKS.register("stadium_floodlight",
            () -> new StadiumFloodlightBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 15)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> STADIUM_FLOODLIGHT_ITEM =
            ITEMS.registerSimpleBlockItem(STADIUM_FLOODLIGHT);

    /** Invisible light source that floodlights place in their beam; has no item. */
    public static final DeferredBlock<FloodlightBeamBlock> FLOODLIGHT_BEAM = BLOCKS.register("floodlight_beam",
            () -> new FloodlightBeamBlock(BlockBehaviour.Properties.of()
                    .lightLevel(state -> 15)
                    .replaceable()
                    .noCollission()
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY)));

    @SuppressWarnings("DataFlowIssue") // the data fixer type may be null for mod block entities
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StadiumFloodlightBlockEntity>>
            STADIUM_FLOODLIGHT_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.register("stadium_floodlight",
                    () -> BlockEntityType.Builder.of(StadiumFloodlightBlockEntity::new, STADIUM_FLOODLIGHT.get())
                            .build(null));

    /** Invisible entity a player rides while sitting on a seat block. */
    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT = ENTITY_TYPES.register("seat",
            () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.001F, 0.001F)
                    .noSummon()
                    .noSave()
                    .clientTrackingRange(10)
                    .build("seat"));

    private Registration() {
    }

    static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
    }
}
