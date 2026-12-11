package de.nvclas.phase.registries.fluids;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.PhaseBlocks;
import de.nvclas.phase.registries.PhaseItems;
import lombok.experimental.UtilityClass;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@UtilityClass
public class PhaseFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Phase.MODID);

    public static final DeferredHolder<Fluid, BaseFlowingFluid> LIQUID_TIME = FLUIDS.register("liquid_time",
            () -> new BaseFlowingFluid.Source(PhaseFluids.LIQUID_TIME_PROPERTIES));
    public static final DeferredHolder<Fluid, BaseFlowingFluid> FLOWING_LIQUID_TIME = FLUIDS.register(
            "flowing_liquid_time", () -> new BaseFlowingFluid.Flowing(PhaseFluids.LIQUID_TIME_PROPERTIES));

    // Must be declared after the two holders above: it receives them as suppliers when it is created.
    // The qualified PhaseFluids.* name in the lambdas avoids an illegal forward reference.
    public static final BaseFlowingFluid.Properties LIQUID_TIME_PROPERTIES = new BaseFlowingFluid.Properties(
            PhaseFluidTypes.LIQUID_TIME, LIQUID_TIME, FLOWING_LIQUID_TIME)
            .explosionResistance(1000.0f)
            .tickRate(3)
            .slopeFindDistance(3)
            .levelDecreasePerBlock(1)
            .bucket(PhaseItems.LIQUID_TIME_BUCKET)
            .block(PhaseBlocks.LIQUID_TIME);

    public static void register(IEventBus modEventBus) {
        FLUIDS.register(modEventBus);
    }
}
