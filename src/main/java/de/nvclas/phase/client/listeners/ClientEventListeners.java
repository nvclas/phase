package de.nvclas.phase.client.listeners;

import de.nvclas.phase.Phase;
import de.nvclas.phase.client.dimension.PhaseDimensionEffects;
import de.nvclas.phase.client.fluid.ClientFluidVisuals;
import de.nvclas.phase.client.sounds.LiquidTimeAmbientSound;
import de.nvclas.phase.registries.fluids.PhaseFluidTypes;
import de.nvclas.phase.worldgen.PhaseDimensionTypes;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Client-only listeners. {@code Dist.CLIENT} keeps this class from even being loaded on a dedicated server.
 */
@EventBusSubscriber(modid = Phase.MODID, value = Dist.CLIENT)
@UtilityClass
public class ClientEventListeners {
    private static LiquidTimeAmbientSound liquidTimeAmbientSound;

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ClientFluidVisuals::setupRenderLayers);
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        ClientFluidVisuals.registerClientExtensions(event);
    }

    @SubscribeEvent
    public static void onRegisterDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(PhaseDimensionTypes.EFFECTS_ID, new PhaseDimensionEffects());
    }

    /**
     * Starts the ambient loop when the player dives into Liquid Time; the sound stops itself after fading out.
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) {
            if (liquidTimeAmbientSound != null) {
                minecraft.getSoundManager().stop(liquidTimeAmbientSound);
                liquidTimeAmbientSound = null;
            }
            return;
        }

        if (liquidTimeAmbientSound != null && liquidTimeAmbientSound.isStopped()) {
            liquidTimeAmbientSound = null;
        }

        if (liquidTimeAmbientSound == null && minecraft.player.isEyeInFluidType(PhaseFluidTypes.LIQUID_TIME.get())) {
            liquidTimeAmbientSound = new LiquidTimeAmbientSound(minecraft.player);
            minecraft.getSoundManager().play(liquidTimeAmbientSound);
        }
    }
}
