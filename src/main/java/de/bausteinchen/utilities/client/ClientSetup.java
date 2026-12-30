package de.bausteinchen.utilities.client;

import de.bausteinchen.utilities.BauSteinchenUtilities;
import de.bausteinchen.utilities.Registration;
import de.bausteinchen.utilities.block.CopycatBlock;
import de.bausteinchen.utilities.block.StadiumSeatBlock;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = BauSteinchenUtilities.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // The seat entity is invisible: only the player sitting on it is drawn.
        event.registerEntityRenderer(Registration.SEAT.get(), NoopRenderer::new);
    }

    /** Tints the plastic parts (tint index 0 in the models) with the seat's dye color. */
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tintIndex == 0
                        ? state.getValue(StadiumSeatBlock.COLOR).getTextureDiffuseColor()
                        : -1,
                Registration.STADIUM_SEAT.get(), Registration.RAILED_STADIUM_SEAT.get(),
                Registration.STADIUM_STEP_SEAT.get(), Registration.PADDED_STADIUM_SEAT.get(),
                Registration.PADDED_STADIUM_SLAB_SEAT.get());
    }

    /** Seat items always show the default color, yellow. */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? DyeColor.YELLOW.getTextureDiffuseColor() : -1,
                Registration.STADIUM_SEAT_ITEM.get(), Registration.RAILED_STADIUM_SEAT_ITEM.get(),
                Registration.STADIUM_STEP_SEAT_ITEM.get(), Registration.PADDED_STADIUM_SEAT_ITEM.get(),
                Registration.PADDED_STADIUM_SLAB_SEAT_ITEM.get());
    }

    /** Lets copycat blocks show the texture of the block they copy (not the items, which keep their own look). */
    @SubscribeEvent
    public static void wrapCopycatModels(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((location, model) ->
                BuiltInRegistries.BLOCK.get(location.id()) instanceof CopycatBlock
                        && !"inventory".equals(location.variant())
                        ? new CopycatModel(model)
                        : model);
    }
}
