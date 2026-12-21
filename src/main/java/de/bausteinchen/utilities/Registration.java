package de.bausteinchen.utilities;

import de.bausteinchen.utilities.block.RailedStadiumSeatBlock;
import de.bausteinchen.utilities.block.StadiumSeatBlock;
import de.bausteinchen.utilities.entity.SeatEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All blocks, items and entities of the mod. */
public final class Registration {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BauSteinchenUtilities.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BauSteinchenUtilities.MOD_ID);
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
        ENTITY_TYPES.register(modEventBus);
    }
}
