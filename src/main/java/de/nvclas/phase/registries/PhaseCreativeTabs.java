package de.nvclas.phase.registries;

import de.nvclas.phase.Phase;
import lombok.experimental.UtilityClass;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@UtilityClass
public class PhaseCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(
            Registries.CREATIVE_MODE_TAB, Phase.MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PHASE = CREATIVE_MODE_TABS.register(
            Phase.MODID,
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + Phase.MODID))
                    .icon(() -> new ItemStack(PhaseItems.UNSTABLE_PHASE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(PhaseItems.UNSTABLE_PHASE.get());
                        output.accept(PhaseBlocks.FRACTURED_STONE.get());
                        output.accept(PhaseBlocks.FRACTURED_COBBLESTONE.get());
                        output.accept(PhaseBlocks.PULSING_GRASS.get());
                        output.accept(PhaseBlocks.PULSING_DIRT.get());
                        output.accept(PhaseItems.LIQUID_TIME_BUCKET.get());
                    })
                    .build());

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
