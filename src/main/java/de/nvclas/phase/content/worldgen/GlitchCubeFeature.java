package de.nvclas.phase.content.worldgen;

import de.nvclas.phase.registries.PhaseBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * FEATURE-TYP: EIN SCHWEBENDER GLITCH-WÜRFEL.
 *
 * <p>Ein Würfel in der Luft, hauptsächlich aus einem Block mit ein paar "falschen" Blöcken dazwischen, wie ein
 * Darstellungsfehler. Diese Klasse weiß nur, <em>wie</em> der Würfel gebaut wird. <em>Wo</em> versucht wird,
 * ihn zu bauen (zufällige Position und Höhe), steht im Placed Feature in {@code PhaseFeatureKeys}.
 *
 * <p>Ein Feature-Typ hat immer eine Methode {@link #place}, die das Spiel aufruft. Sie bekommt einen Kontext mit
 * der Welt, einer Zufallsquelle und der Position ({@code origin}). Rückgabe: {@code true}, wenn etwas gebaut
 * wurde.
 */
public class GlitchCubeFeature extends Feature<NoneFeatureConfiguration> {
    /**
     * Kantenlänge des Würfels in Blöcken, zufällig zwischen Minimum und Maximum (jeweils eingeschlossen).
     */
    private static final int MIN_SIZE = 2;
    private static final int MAX_SIZE = 5;
    /**
     * Chance that a block of the cube is taken from the whole palette instead of the cube's main block.
     */
    private static final float WRONG_BLOCK_CHANCE = 0.25F;

    /**
     * Der Codec sagt, wie die Einstellungen aus JSON gelesen werden. "None" = dieses Feature hat keine.
     */
    public GlitchCubeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        // level: die Welt, in die gebaut wird. random: Zufall, der pro Chunk und Seed reproduzierbar ist.
        // origin: die Ecke des Würfels (die Position, die die Placement Modifier ausgewählt haben).
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockState[] palette = {
                Blocks.MAGENTA_CONCRETE.defaultBlockState(),
                Blocks.BLACK_CONCRETE.defaultBlockState(),
                PhaseBlocks.FRACTURED_COBBLESTONE.get().defaultBlockState()
        };
        // Der Hauptblock des Würfels, zufällig aus der Palette.
        BlockState mainBlock = palette[random.nextInt(palette.length)];
        int size = MIN_SIZE + random.nextInt(MAX_SIZE - MIN_SIZE + 1);

        // Only place the cube if the whole volume is free, it should never cut into the terrain.
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(size - 1, size - 1, size - 1))) {
            if (!level.isEmptyBlock(pos)) {
                return false;
            }
        }

        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(size - 1, size - 1, size - 1))) {
            BlockState state = random.nextFloat() < WRONG_BLOCK_CHANCE ? palette[random.nextInt(palette.length)]
                    : mainBlock;
            // UPDATE_CLIENTS: Clients bekommen die Änderung mitgeteilt, es werden aber keine Nachbarblöcke
            // aktualisiert (was beim Weltbau nur unnötig Zeit kostet).
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
