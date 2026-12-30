package de.bausteinchen.utilities;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(BauSteinchenUtilities.MOD_ID)
public class BauSteinchenUtilities {
    public static final String MOD_ID = "bausteinchen_utilities";

    public BauSteinchenUtilities(IEventBus modEventBus) {
        Registration.register(modEventBus);
        modEventBus.addListener(BauSteinchenUtilities::addCreativeTabItems);
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(Registration.STADIUM_FLOODLIGHT_ITEM.get());
            event.accept(Registration.STADIUM_SEAT_ITEM.get());
            event.accept(Registration.RAILED_STADIUM_SEAT_ITEM.get());
            event.accept(Registration.PADDED_STADIUM_SEAT_ITEM.get());
            event.accept(Registration.PADDED_STADIUM_SLAB_SEAT_ITEM.get());
            event.accept(Registration.STADIUM_STEP_SEAT_ITEM.get());
        }
    }
}
