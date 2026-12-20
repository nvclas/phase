package de.nvclas.phase.content.worldgen;

import de.nvclas.phase.registries.PhaseBlocks;
import de.nvclas.phase.registries.fluids.PhaseFluids;
import de.nvclas.phase.worldgen.PhaseBiomes;
import de.nvclas.phase.worldgen.PhaseDensityFunctions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * FEATURE-TYP: FÜLLT DIE FLUSSBETTEN MIT LIQUID TIME.
 *
 * <p>Den Graben hat schon der Gelände-Generator gegraben (siehe {@code PhaseDensityFunctions}, Abschnitt
 * "river"). Dieses Feature gießt die Flüssigkeit hinein. Das geht nicht über den Meeresspiegel, denn der
 * würde die ganze Dimension fluten, auch den Void zwischen den Inseln. Deshalb dieser Umweg: Für jede Spalte
 * des Chunks, die im Biom Time Rivers liegt, wird von der Bodenoberfläche bis zur Flusshöhe gefüllt.
 *
 * <p>Es fasst nur die 16x16 Spalten des Chunks an, für den es gerade läuft, damit Nachbar-Chunks immer
 * zusammenpassen (sonst gäbe es Kanten im Fluss).
 */
public class TimeRiverFeature extends Feature<NoneFeatureConfiguration> {
    /**
     * Der Codec sagt, wie die Einstellungen aus JSON gelesen werden. "None" = dieses Feature hat keine.
     */
    public TimeRiverFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        // level: die Welt, in die gebaut wird (zum Lesen und Schreiben von Blöcken).
        WorldGenLevel level = context.level();
        // Without placement modifiers the origin is the corner of the chunk being decorated.
        BlockPos chunkOrigin = context.origin();
        // Der Block, der die Flüssigkeit darstellt (die Quelle von Liquid Time).
        BlockState fluid = PhaseBlocks.LIQUID_TIME.get().defaultBlockState();
        boolean placedAny = false;

        // Alle 16x16 Spalten des Chunks durchgehen: dx und dz sind die Position innerhalb des Chunks.
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = chunkOrigin.getX() + dx;
                int z = chunkOrigin.getZ() + dz;

                // Biom prüfen (auf Flusshöhe): nur Spalten im Biom Time Rivers werden gefüllt.
                if (!level.getBiome(new BlockPos(x, PhaseDensityFunctions.RIVER_FLUID_Y, z))
                        .is(PhaseBiomes.TIME_RIVERS)) {
                    continue;
                }

                // Die Heightmap liefert den ersten freien Block über dem höchsten Block der Spalte. Im Void
                // zwischen den Inseln ist das der Weltboden. Diese Spalten überspringen wir, sonst würden sie
                // bis ganz nach unten mit Flüssigkeit gefüllt.
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (surface <= level.getMinBuildHeight() + 1) {
                    continue;
                }

                // Von dort nach oben bis zur Flusshöhe mit Liquid Time füllen. Stößt man auf einen festen Block,
                // ist man schon über dem Ufer oder in einer Wand: abbrechen.
                for (int y = surface; y <= PhaseDensityFunctions.RIVER_FLUID_Y; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.isEmptyBlock(pos)) {
                        break;
                    }
                    level.setBlock(pos, fluid, Block.UPDATE_CLIENTS);
                    placedAny = true;
                }

                // Let the top layer flow if it ends up next to air, e.g. where a river reaches the island edge.
                BlockPos top = new BlockPos(x, PhaseDensityFunctions.RIVER_FLUID_Y, z);
                if (level.getBlockState(top).is(PhaseBlocks.LIQUID_TIME.get())) {
                    level.scheduleTick(top, PhaseFluids.LIQUID_TIME.get(), 0);
                }
            }
        }
        return placedAny;
    }
}
