package de.nvclas.phase.worldgen;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.PhaseBlocks;
import lombok.experimental.UtilityClass;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.List;

/**
 * DAS REZEPT FÜR DAS GELÄNDE ("Noise Settings").
 *
 * <p>Hier wird alles zusammengesteckt, was das Gelände ausmacht:
 * <ul>
 *   <li>der <b>Noise-Router</b>: eine Tabelle mit 15 Plätzen, in die man Dichtefunktionen steckt. Wichtig sind
 *       {@code finalDensity} (die Geländeform, siehe {@link PhaseDensityFunctions}) sowie die Klimawerte, die die
 *       Biomquelle liest</li>
 *   <li>der <b>Standardblock</b> (woraus das Gelände besteht) und die <b>Standardflüssigkeit</b></li>
 *   <li>die <b>Oberflächenregeln</b> (Surface Rules): welche Blöcke die Oberfläche bedecken (z.B. Gras)</li>
 * </ul>
 * Datagen schreibt das als JSON; der Chunk-Generator ({@link PhaseChunkGenerator}) benutzt es.
 */
@UtilityClass
public class PhaseNoiseSettings {
    /**
     * Schlüssel (Adresse) dieser Einstellungen: "phase:the_phase".
     */
    public static final ResourceKey<NoiseGeneratorSettings> THE_PHASE = ResourceKey.create(
            Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(Phase.MODID, "the_phase"));

    /**
     * Below the lowest block of the world. The game fills all air below the sea level with the default fluid, so
     * a sea level inside the world would flood the void between the islands.
     */
    private static final int SEA_LEVEL = -64;

    /**
     * Baut und registriert die Einstellungen (läuft beim Datagen).
     */
    public static void bootstrap(BootstrapContext<NoiseGeneratorSettings> context) {
        // The climate noises continents, erosion, ridges and depth are taken from the vanilla overworld, because
        // the biome source needs them. Temperature and humidity are our own (see below). The terrain shape is ours.
        NoiseRouter overworld = NoiseGeneratorSettings.overworld(context, false, false).noiseRouter();

        // "noises" ist das Nachschlagewerk für alle Vanilla-Rauschen. Jedes hat einen Namen, z.B. Noises.SURFACE.
        HolderGetter<NormalNoise.NoiseParameters> noises = context.lookup(Registries.NOISE);
        DensityFunction islands = PhaseDensityFunctions.islandShape(overworld.continents(), overworld.ridges(),
                noises.getOrThrow(Noises.SURFACE));

        // Our own, smaller-scale versions of the two climate noises that decide where which biome is.
        DensityFunction temperature = PhaseDensityFunctions.climate(noises.getOrThrow(Noises.SHIFT),
                noises.getOrThrow(Noises.TEMPERATURE));
        DensityFunction humidity = PhaseDensityFunctions.climate(noises.getOrThrow(Noises.SHIFT),
                noises.getOrThrow(Noises.VEGETATION));

        // Die endgültige Geländeform: Inselform plus Rauheit. Wo sie über 0 ist, entsteht ein Block.
        DensityFunction finalDensity = PhaseDensityFunctions.withRoughness(islands,
                noises.getOrThrow(Noises.CAVE_CHEESE));

        // Der Router hat 15 feste Plätze in dieser Reihenfolge. "none" = Funktion, die überall 0 liefert,
        // also: Platz ungenutzt.
        DensityFunction none = DensityFunctions.zero();
        NoiseRouter router = new NoiseRouter(
                none, none, none, none, // Plätze 1-4: Grundwasser-/Lavaebenen (Aquifer). Bei uns aus.
                temperature,            // Platz 5: Temperatur (für die Biomquelle)
                humidity,               // Platz 6: Feuchtigkeit (für die Biomquelle)
                overworld.continents(), // Platz 7: Land/Meer (für die Biomquelle und für unsere Inseln)
                overworld.erosion(),    // Platz 8: Erosion (von der Biomquelle verlangt, bei uns ungenutzt)
                overworld.depth(),      // Platz 9: Tiefe (ebenso)
                overworld.ridges(),     // Platz 10: "Ridges" = weirdness: unsere Flüsse folgen seinen Nullstellen
                // Platz 11: Wird benutzt, um die Oberfläche für die Surface Rules zu finden, muss also dieselben
                // Inseln beschreiben.
                islands,
                finalDensity,           // Platz 12: DIE Geländeform
                none, none, none);      // Plätze 13-15: Erzadern. Bei uns aus.

        context.register(THE_PHASE, new NoiseGeneratorSettings(
                // Höhenbereich (gleich wie im Dimensionstyp) und Zellgröße. 2 und 1 bedeuten Zellen, die
                // 8 Blöcke breit (2*4) und 4 hoch (1*4) sind. Das Gelände wird nur an den Zellecken berechnet
                // und dazwischen gemischt. Das nutzen auch das End und Vanilla-Schwebeinseln.
                NoiseSettings.create(PhaseDimensionTypes.MIN_Y, PhaseDimensionTypes.HEIGHT, 2, 1),
                PhaseBlocks.FRACTURED_STONE.get().defaultBlockState(), // Standardblock: das "Gestein" der Welt
                PhaseBlocks.LIQUID_TIME.get().defaultBlockState(),     // Standardflüssigkeit (unter dem Meeresspiegel)
                router,
                surfaceRule(),                                         // Oberflächenregeln
                List.of(),                                             // Spawn-Ziele für die Biomsuche: unnötig
                SEA_LEVEL,
                false,                                                 // Mob-Erzeugung beim Weltbau abschalten: nein
                false,                                                 // Aquifer (unterirdisches Wasser): aus
                false,                                                 // Erzadern: aus
                false));                                               // alte Zufallsquelle: nein
    }

    /**
     * DIE OBERFLÄCHENREGELN (Surface Rules). Nachdem das Gelände aus Stein besteht, ersetzen diese Regeln
     * Blöcke nahe der Oberfläche, etwa durch Gras und Erde.
     *
     * <p>Sie werden für jeden Block von oben nach unten geprüft, und die <b>erste</b> passende entscheidet.
     * {@code ifTrue(Bedingung, Ergebnis)} heißt "wenn die Bedingung stimmt, dann dieser Block" und
     * {@code sequence(a, b, c)} heißt "probiere a, dann b, dann c". Nützliche Bedingungen:
     * <ul>
     *   <li>{@code ON_FLOOR}: oberster Block einer festen Fläche (Luft darüber)</li>
     *   <li>{@code UNDER_FLOOR}: bis ein paar Blöcke unter einer solchen Fläche</li>
     *   <li>{@code isBiome(...)}: nur in diesem Biom</li>
     *   <li>{@code noiseCondition(...)}: Zufallsmuster (Flecken)</li>
     *   <li>{@code yBlockCheck(...)}: nur ab einer bestimmten Höhe</li>
     * </ul>
     */
    private static SurfaceRules.RuleSource surfaceRule() {
        SurfaceRules.RuleSource grass = SurfaceRules.state(PhaseBlocks.PULSING_GRASS.get().defaultBlockState());
        SurfaceRules.RuleSource dirt = SurfaceRules.state(PhaseBlocks.PULSING_DIRT.get().defaultBlockState());

        // Gras nur, wenn der Block nicht unter einer Flüssigkeit liegt (waterBlockCheck), sonst Erde.
        SurfaceRules.RuleSource topLayer = SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(0, 0), grass), dirt);

        // No bedrock: below the islands is the void.
        // Vanilla guards this with abovePreliminarySurface(), but that value is only computed at the four corners
        // of a chunk and interpolated. With islands, a corner in the void breaks the whole chunk (no grass at all),
        // so we limit the layer by height instead: deep caves keep their bare stone.
        return SurfaceRules.ifTrue(
                SurfaceRules.yBlockCheck(VerticalAnchor.absolute(PhaseDensityFunctions.TOP_Y - 40), 0),
                SurfaceRules.sequence(
                        // Special biomes first: the first matching rule wins, so they must come before the default.
                        SurfaceRules.ifTrue(SurfaceRules.isBiome(PhaseBiomes.STATIC_FIELDS), staticFieldsRule()),
                        SurfaceRules.ifTrue(SurfaceRules.isBiome(PhaseBiomes.THE_TEAR), theTearRule()),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, topLayer),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, dirt)));
    }

    /**
     * Boden für das Biom The Tear: kahler, dunkler Boden mit Adern aus weinendem Obsidian (leuchtet, tropft
     * lila Partikel).
     */
    private static SurfaceRules.RuleSource theTearRule() {
        SurfaceRules.RuleSource crying = SurfaceRules.state(Blocks.CRYING_OBSIDIAN.defaultBlockState());
        SurfaceRules.RuleSource cobble = SurfaceRules.state(
                PhaseBlocks.FRACTURED_COBBLESTONE.get().defaultBlockState());

        // noiseCondition(Rauschen, von, bis): wahr, wo der Rauschwert zwischen "von" und "bis" liegt.
        // NETHER_WART ist ein Vanilla-Rauschen mit kurzer Wellenlänge, das ergibt kleine Flecken.
        return SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.sequence(
                        // Only the top of the noise range, so the veins stay rare.
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.NETHER_WART, 0.5, 10.0), crying),
                        cobble)),
                SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, cobble));
    }

    /**
     * Boden für das Biom Static Fields: Flecken in Magenta und Schwarz wie eine fehlende Textur, dazwischen
     * Fractured Cobblestone.
     */
    private static SurfaceRules.RuleSource staticFieldsRule() {
        SurfaceRules.RuleSource magenta = SurfaceRules.state(Blocks.MAGENTA_CONCRETE.defaultBlockState());
        SurfaceRules.RuleSource black = SurfaceRules.state(Blocks.BLACK_CONCRETE.defaultBlockState());
        SurfaceRules.RuleSource cobble = SurfaceRules.state(
                PhaseBlocks.FRACTURED_COBBLESTONE.get().defaultBlockState());

        // A vanilla noise with a short wavelength (about 8 blocks) gives small patches; the value of the noise at
        // the block decides which block it becomes.
        return SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.NETHER_WART, 0.1, 10.0), magenta),
                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.NETHER_WART, -10.0, -0.1), black),
                        cobble)),
                SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, cobble));
    }
}
