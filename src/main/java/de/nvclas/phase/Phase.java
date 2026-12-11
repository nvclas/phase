package de.nvclas.phase;

import com.mojang.logging.LogUtils;
import de.nvclas.phase.registries.PhaseBlocks;
import de.nvclas.phase.registries.PhaseCreativeTabs;
import de.nvclas.phase.registries.PhaseItems;
import de.nvclas.phase.registries.PhaseSounds;
import de.nvclas.phase.registries.fluids.PhaseFluidTypes;
import de.nvclas.phase.registries.fluids.PhaseFluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Mod entry point: only hooks up the registries. Event handlers register themselves through
 * {@link net.neoforged.fml.common.EventBusSubscriber}.
 */
@Mod(Phase.MODID)
public class Phase {
    public static final String MODID = "phase";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Phase(IEventBus modEventBus) {
        PhaseItems.register(modEventBus);
        PhaseBlocks.register(modEventBus);
        PhaseFluids.register(modEventBus);
        PhaseFluidTypes.register(modEventBus);
        PhaseSounds.register(modEventBus);
        PhaseCreativeTabs.register(modEventBus);
    }
}
