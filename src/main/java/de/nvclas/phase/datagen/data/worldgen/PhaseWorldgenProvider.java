package de.nvclas.phase.datagen.data.worldgen;

import de.nvclas.phase.Phase;
import de.nvclas.phase.worldgen.PhaseBiomes;
import de.nvclas.phase.worldgen.PhaseCarvers;
import de.nvclas.phase.worldgen.PhaseDimensionTypes;
import de.nvclas.phase.worldgen.PhaseDimensions;
import de.nvclas.phase.worldgen.PhaseFeatureKeys;
import de.nvclas.phase.worldgen.PhaseNoiseSettings;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * ERZEUGT AUS DEM CODE DIE JSON-DATEIEN der Dimension (Run-Konfiguration "Phase: Data").
 *
 * <p>Zwei Arten von Registern gibt es in Minecraft:
 * <ul>
 *   <li><b>Statische</b> (Blöcke, Items, Feature-<em>Typen</em>, Chunk-Generator-Typen): fest im Code, werden beim
 *       Start registriert.</li>
 *   <li><b>Dynamische</b> (Biome, Dimensionen, Noise-Settings, Configured/Placed Features, Carver): Daten, die
 *       aus JSON-Dateien geladen werden. Genau diese schreibt dieser Provider. Die fertigen Dateien landen in
 *       {@code src/generated/resources/data/phase/...}.</li>
 * </ul>
 * So müssen wir keine JSON von Hand schreiben, sondern bauen alles in Java.
 */
public class PhaseWorldgenProvider extends DatapackBuiltinEntriesProvider {
    // Die Reihenfolge zählt: Ein Eintrag darf nur auf Register verweisen, die weiter oben stehen. Zum Beispiel
    // verweist ein Biom auf Features und Carver, also müssen die davor kommen. Jede Zeile heißt:
    // "Register X wird von der Methode Y befüllt".
    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.DIMENSION_TYPE, PhaseDimensionTypes::bootstrap)
            .add(Registries.CONFIGURED_FEATURE, PhaseFeatureKeys::bootstrapConfigured)
            .add(Registries.PLACED_FEATURE, PhaseFeatureKeys::bootstrapPlaced)
            .add(Registries.CONFIGURED_CARVER, PhaseCarvers::bootstrap)
            .add(Registries.BIOME, PhaseBiomes::bootstrap)
            .add(Registries.NOISE_SETTINGS, PhaseNoiseSettings::bootstrap)
            .add(Registries.LEVEL_STEM, PhaseDimensions::bootstrap);

    /**
     * Neue Worldgen-Daten fügst du hier nicht ein, sondern in der jeweiligen Bootstrap-Methode. Nur ein ganz
     * neues Register bräuchte eine neue Zeile oben. "Set.of(Phase.MODID)" bedeutet: nur Dateien unseres Mods
     * erzeugen.
     */
    public PhaseWorldgenProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(Phase.MODID));
    }
}
