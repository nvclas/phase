package de.nvclas.phase.worldgen;

import com.mojang.datafixers.util.Pair;
import de.nvclas.phase.Phase;
import lombok.experimental.UtilityClass;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.util.List;

/**
 * DIE DIMENSION SELBST.
 *
 * <p>Eine Dimension besteht aus zwei Teilen, die ein {@link LevelStem} verbindet:
 * <ol>
 *   <li>dem <b>Dimensionstyp</b> (die Regeln: Höhe, Licht, Himmel ... siehe {@link PhaseDimensionTypes})</li>
 *   <li>dem <b>Chunk-Generator</b> (wie die Welt entsteht). Der besteht wieder aus
 *     <ul>
 *       <li>einer <b>Biomquelle</b>: entscheidet, welches Biom wo liegt (siehe {@link #biomeSource})</li>
 *       <li>den <b>Noise-Settings</b>: Geländeform und Oberflächenblöcke (siehe {@link PhaseNoiseSettings})</li>
 *     </ul></li>
 * </ol>
 * Diese Klasse wird beim Datagen (Run-Konfiguration "Phase: Data") in eine JSON-Datei umgewandelt.
 * Das Spiel liest dann nur noch die JSON.
 */
@UtilityClass
public class PhaseDimensions {
    private static final ResourceLocation THE_PHASE_ID = ResourceLocation.fromNamespaceAndPath(Phase.MODID,
            "the_phase");

    /**
     * Key of the dimension definition (data pack side).
     */
    public static final ResourceKey<LevelStem> THE_PHASE_STEM = ResourceKey.create(Registries.LEVEL_STEM,
            THE_PHASE_ID);
    /**
     * Key of the loaded world at runtime, e.g. for teleporting: {@code server.getLevel(THE_PHASE_LEVEL)}.
     */
    public static final ResourceKey<Level> THE_PHASE_LEVEL = ResourceKey.create(Registries.DIMENSION, THE_PHASE_ID);

    /**
     * Humidity from which on the Corrupted Chunks biome lives.
     */
    private static final float CORRUPTED_CHUNKS_HUMIDITY = 0.6F;
    /**
     * "Egal"-Bereich: passt auf jeden Wert (alle Klimawerte liegen zwischen -1 und 1). Wird für alle
     * Klimawerte benutzt, die ein Biom nicht einschränken will.
     */
    private static final Climate.Parameter ANY = Climate.Parameter.span(-1.0F, 1.0F);

    /**
     * Wird beim Datagen aufgerufen und registriert die Dimension. "context.lookup" holt Verweise auf Dinge, die
     * schon vorher registriert wurden (Dimensionstyp, Biome, Noise-Settings). Deshalb ist die Reihenfolge in
     * {@code PhaseWorldgenProvider} wichtig.
     */
    public static void bootstrap(BootstrapContext<LevelStem> context) {
        HolderGetter<DimensionType> dimensionTypes = context.lookup(Registries.DIMENSION_TYPE);
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<NoiseGeneratorSettings> noiseSettings = context.lookup(Registries.NOISE_SETTINGS);

        context.register(THE_PHASE_STEM, new LevelStem(
                dimensionTypes.getOrThrow(PhaseDimensionTypes.THE_PHASE),
                new PhaseChunkGenerator(biomeSource(biomes),
                        noiseSettings.getOrThrow(PhaseNoiseSettings.THE_PHASE))));
    }

    /**
     * DIE BIOMQUELLE: Wo liegt welches Biom?
     *
     * <p>An jeder Position berechnet das Spiel sechs Klimawerte (jeweils zwischen -1 und 1):
     * <ul>
     *   <li><b>temperature</b>: Temperatur (unser eigenes Rauschen, siehe PhaseNoiseSettings)</li>
     *   <li><b>humidity</b>: Feuchtigkeit (ebenfalls eigenes Rauschen)</li>
     *   <li><b>continentalness</b>: Land vs. Meer (bei uns: wo Inseln sind, von uns nicht benutzt = ANY)</li>
     *   <li><b>erosion</b>: Flachheit des Geländes (von uns nicht benutzt)</li>
     *   <li><b>depth</b>: Tiefe unter der Oberfläche (von uns nicht benutzt)</li>
     *   <li><b>weirdness</b>: ein Rauschen, dessen Nullstellen bei uns die Flussläufe sind</li>
     * </ul>
     * Jedes Biom bekommt unten für jeden der sechs Werte einen <em>Bereich</em> (z.B. Feuchtigkeit von 0.1 bis 1).
     * Das Spiel wählt an jeder Position das Biom, dessen Bereiche am nächsten an den gemessenen Werten liegen.
     * Lücken zwischen den Bereichen sind deshalb kein Problem.
     *
     * <p>Der siebte Wert, <b>offset</b>, ist ein Aufschlag auf die "Entfernung" des Bioms. Ein kleinerer Offset
     * gewinnt bei Gleichstand. Beispiel: Flüsse (0) schlagen Static Fields (0.005), die schlagen Plains (0.01).
     *
     * <p><b>Neues Biom einhängen:</b> eine weitere {@code entry(...)}-Zeile in die Liste unten schreiben. Zuerst
     * muss das Biom in {@link PhaseBiomes} existieren.
     */
    private static MultiNoiseBiomeSource biomeSource(HolderGetter<Biome> biomes) {
        return MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(List.of(
                // Dry half of the world. The small offset makes this biome lose ties against the rivers.
                entry(biomes, PhaseBiomes.FRACTURED_PLAINS,
                        ANY, Climate.Parameter.span(-1.0F, 0.1F), ANY, ANY, ANY, ANY, 0.01F),
                // Humid half of the world.
                entry(biomes, PhaseBiomes.PULSING_WOODS,
                        ANY, Climate.Parameter.span(0.1F, 1.0F), ANY, ANY, ANY, ANY, 0.01F),
                // The hot regions. Offset between rivers (0) and the others (0.01): in a tie rivers win over
                // Static Fields, and those win over plains and woods.
                entry(biomes, PhaseBiomes.STATIC_FIELDS,
                        Climate.Parameter.span(0.55F, 1.0F), ANY, ANY, ANY, ANY, ANY, 0.005F),
                // Very humid regions. The offset is the lowest of all except the rivers, so it wins over woods,
                // Static Fields and The Tear. The chunk glitches themselves are done by PhaseChunkGenerator.
                entry(biomes, PhaseBiomes.CORRUPTED_CHUNKS,
                        ANY, Climate.Parameter.span(CORRUPTED_CHUNKS_HUMIDITY, 1.0F),
                        ANY, ANY, ANY, ANY, 0.003F),
                // The cold regions.
                entry(biomes, PhaseBiomes.THE_TEAR,
                        Climate.Parameter.span(-1.0F, -0.45F), ANY, ANY, ANY, ANY, ANY, 0.005F),
                // Weirdness close to 0 is where our terrain digs the river trench (see PhaseDensityFunctions), so
                // the biome must cover the same strip everywhere, up to the island edges.
                entry(biomes, PhaseBiomes.TIME_RIVERS,
                        ANY, ANY, ANY, ANY, ANY,
                        Climate.Parameter.span(-0.05F, 0.05F), 0.0F))));
    }

    /**
     * Verpackt ein Biom mit seinen sieben Klimawerten zu einem Eintrag der Biomquelle. Die Parameter sind in der
     * Reihenfolge: Biom, dann die Bereiche für temperature, humidity, continentalness, erosion, depth, weirdness
     * und zuletzt der offset (siehe {@link #biomeSource}).
     * {@code Climate.quantizeCoord} rechnet den Offset in das Zahlenformat um, das das Spiel intern nutzt.
     */
    private static Pair<Climate.ParameterPoint, Holder<Biome>> entry(HolderGetter<Biome> biomes,
            ResourceKey<Biome> biome, Climate.Parameter temperature, Climate.Parameter humidity,
            Climate.Parameter continentalness, Climate.Parameter erosion, Climate.Parameter depth,
            Climate.Parameter weirdness, float offset) {
        return Pair.of(new Climate.ParameterPoint(temperature, humidity, continentalness, erosion, depth, weirdness,
                Climate.quantizeCoord(offset)), biomes.getOrThrow(biome));
    }
}
