package de.nvclas.phase.datagen.assets;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.PhaseBlocks;
import de.nvclas.phase.registries.PhaseItems;
import de.nvclas.phase.worldgen.PhaseDimensions;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class PhaseDeLanguageProvider extends LanguageProvider {

    public PhaseDeLanguageProvider(PackOutput output) {
        super(output, Phase.MODID, "de_de");
    }

    @Override
    protected void addTranslations() {
        // Items
        addItem(PhaseItems.UNSTABLE_PHASE, "Instabile Phase");
        addItem(PhaseItems.LIQUID_TIME_BUCKET, "Flüssige-Zeit-Eimer");

        // Blocks
        addBlock(PhaseBlocks.FRACTURED_STONE, "Fragmentierter Stein");
        addBlock(PhaseBlocks.FRACTURED_COBBLESTONE, "Fragmentierter Bruchstein");
        addBlock(PhaseBlocks.PULSING_GRASS, "Pulsierendes Gras");
        addBlock(PhaseBlocks.PULSING_DIRT, "Pulsierende Erde");

        // Liquids
        addBlock(PhaseBlocks.LIQUID_TIME, "Flüssige Zeit");

        // Dimension
        addDimension(PhaseDimensions.THE_PHASE_LEVEL, "Die Phase");

        // Creative Tab
        add("itemGroup." + Phase.MODID, "Phase");
    }
}
