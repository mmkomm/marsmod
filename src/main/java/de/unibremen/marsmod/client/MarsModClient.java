package de.unibremen.marsmod.client;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.registry.ModBlockEntities;
import de.unibremen.marsmod.registry.ModMenus;
import de.unibremen.marsmod.registry.ModSounds;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

/** Registers what only exists on the client: screens and renderers. */
@EventBusSubscriber(modid = MarsMod.MODID, value = Dist.CLIENT)
public final class MarsModClient {
    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        ModSounds.setLoopPlayer(LoopSounds::play);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.BOX.get(), BoxScreen::new);
        event.register(ModMenus.LARGE_BOX.get(), BoxScreen::new);
    }

    @SubscribeEvent
    static void registerItemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath(MarsMod.MODID, "charge_step"), ChargeStep.MAP_CODEC);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.BOX.get(), BoxRenderer::new);
    }

    private MarsModClient() {
    }
}
