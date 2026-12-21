package de.bausteinchen.utilities.client;

import de.bausteinchen.utilities.BauSteinchenUtilities;
import de.bausteinchen.utilities.Registration;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = BauSteinchenUtilities.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // The seat entity is invisible: only the player sitting on it is drawn.
        event.registerEntityRenderer(Registration.SEAT.get(), NoopRenderer::new);
    }
}
