package de.nvclas.phase.datagen;

import de.nvclas.phase.Phase;
import de.nvclas.phase.datagen.assets.PhaseBlockStateProvider;
import de.nvclas.phase.datagen.assets.PhaseDeLanguageProvider;
import de.nvclas.phase.datagen.assets.PhaseEnLanguageProvider;
import de.nvclas.phase.datagen.assets.PhaseItemModelProvider;
import de.nvclas.phase.datagen.data.loot.PhaseLootTableProvider;
import de.nvclas.phase.datagen.data.tags.PhaseBlockTagsProvider;
import de.nvclas.phase.datagen.data.worldgen.PhaseWorldgenProvider;
import lombok.experimental.UtilityClass;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Phase.MODID)
@UtilityClass
public class PhaseDataGenerator {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput packOutput = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        // Assets (resource pack, client side)
        boolean includeClient = event.includeClient();
        generator.addProvider(includeClient, new PhaseEnLanguageProvider(packOutput));
        generator.addProvider(includeClient, new PhaseDeLanguageProvider(packOutput));
        generator.addProvider(includeClient, new PhaseItemModelProvider(packOutput, existingFileHelper));
        generator.addProvider(includeClient, new PhaseBlockStateProvider(packOutput, existingFileHelper));

        // Data (data pack, server side)
        boolean includeServer = event.includeServer();
        generator.addProvider(includeServer,
                new PhaseBlockTagsProvider(packOutput, lookupProvider, existingFileHelper));
        generator.addProvider(includeServer, new PhaseLootTableProvider(packOutput, lookupProvider));
        generator.addProvider(includeServer, new PhaseWorldgenProvider(packOutput, lookupProvider));
    }
}
