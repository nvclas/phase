package de.nvclas.phase;

import de.nvclas.phase.registries.PhaseBlocks;
import de.nvclas.phase.registries.PhaseChunkGenerators;
import de.nvclas.phase.registries.PhaseCreativeTabs;
import de.nvclas.phase.registries.PhaseFeatures;
import de.nvclas.phase.registries.PhaseItems;
import de.nvclas.phase.registries.PhaseSounds;
import de.nvclas.phase.registries.fluids.PhaseFluidTypes;
import de.nvclas.phase.registries.fluids.PhaseFluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * Mod entry point: only hooks up the registries. Event handlers register themselves through
 * {@link net.neoforged.fml.common.EventBusSubscriber}.
 */
@Mod(Phase.MODID)
public class Phase {
    public static final String MODID = "phase";

    public Phase(IEventBus modEventBus) {
        PhaseItems.register(modEventBus);
        PhaseBlocks.register(modEventBus);
        PhaseFluids.register(modEventBus);
        PhaseFluidTypes.register(modEventBus);
        PhaseFeatures.register(modEventBus);
        PhaseChunkGenerators.register(modEventBus);
        PhaseSounds.register(modEventBus);
        PhaseCreativeTabs.register(modEventBus);
    }
}
