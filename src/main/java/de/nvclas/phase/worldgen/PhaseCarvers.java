package de.nvclas.phase.worldgen;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.PhaseBlocks;
import lombok.experimental.UtilityClass;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.util.valueproviders.TrapezoidFloat;
import net.minecraft.util.valueproviders.UniformFloat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CanyonCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;

/**
 * CARVER: Höhlen und Schluchten.
 *
 * <p>Ein Carver ist eine Art "Fräse": Nachdem das Gelände fertig ist, läuft er als Zufallsweg durch die Welt
 * und entfernt dabei Blöcke. Vanilla hat Höhlen und Canyons. Jedes Biom listet auf, welche Carver dort
 * arbeiten dürfen (siehe {@link PhaseBiomes}). Hier: die tiefen Risse des Bioms The Tear.
 */
@UtilityClass
public class PhaseCarvers {
    /**
     * Schlüssel (Adresse) des Carvers: "phase:tear".
     */
    public static final ResourceKey<ConfiguredWorldCarver<?>> TEAR = ResourceKey.create(
            Registries.CONFIGURED_CARVER, ResourceLocation.fromNamespaceAndPath(Phase.MODID, "tear"));

    /**
     * Registriert den Carver (läuft beim Datagen). Ein Canyon-Carver gräbt einen langen, schmalen, hohen Spalt.
     */
    public static void bootstrap(BootstrapContext<ConfiguredWorldCarver<?>> context) {
        // Only blocks of our own terrain may be cut away. (Vanilla uses a tag for this; a direct list avoids
        // having to create and generate a tag of our own just for this.)
        HolderSet<Block> replaceable = HolderSet.direct(Block::builtInRegistryHolder,
                PhaseBlocks.FRACTURED_STONE.get(), PhaseBlocks.FRACTURED_COBBLESTONE.get(),
                PhaseBlocks.PULSING_GRASS.get(), PhaseBlocks.PULSING_DIRT.get(), Blocks.CRYING_OBSIDIAN);

        // Parameter der Reihe nach (siehe auch die Kommentare an den Zeilen):
        context.register(TEAR, WorldCarver.CANYON.configured(new CanyonCarverConfiguration(
                0.1F,                       // chance per chunk that a rift starts there (0.1 = 10 %)
                // Start height: in the upper half of the islands.
                UniformHeight.of(VerticalAnchor.absolute(PhaseDensityFunctions.TOP_Y - 60),
                        VerticalAnchor.absolute(PhaseDensityFunctions.TOP_Y)),
                // Vertical stretch: vanilla canyons are about 3 times as tall as wide. Ours must cut through
                // islands that are over 100 blocks thick, so they are much taller.
                ConstantFloat.of(16.0F),
                VerticalAnchor.absolute(-64), // below this height cut blocks become lava; below the world: never
                CarverDebugSettings.of(false, Blocks.WARPED_BUTTON.defaultBlockState()),
                replaceable,                // nur diese Blöcke dürfen weggefräst werden
                UniformFloat.of(-0.125F, 0.125F), // how much the rift tilts up and down while it runs
                // Feinform des Risses. Das sind Vanilla-Werte für Canyons, die wir unverändert übernommen haben
                // (die Reihenfolge ist die der Parameter im Spiel):
                // distance_factor, thickness (Breite, hier variabel), width_smoothness (Glättung der Wand),
                // horizontal_radius_factor, vertical_radius_default_factor, vertical_radius_center_factor.
                // Zum Experimentieren sind vor allem Wahrscheinlichkeit (0.1 oben) und yScale (Höhe) wichtig.
                new CanyonCarverConfiguration.CanyonShapeConfiguration(
                        UniformFloat.of(0.75F, 1.0F),
                        TrapezoidFloat.of(0.0F, 6.0F, 2.0F), // the width varies along the rift
                        3, UniformFloat.of(0.75F, 1.0F), 1.0F, 0.0F))));
    }
}
