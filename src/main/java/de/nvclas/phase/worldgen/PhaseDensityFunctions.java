package de.nvclas.phase.worldgen;

import lombok.experimental.UtilityClass;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * DAS TERRAIN ALS FORMEL.
 *
 * <p><b>Grundidee:</b> Minecraft erzeugt Gelände nicht Block für Block "von Hand", sondern fragt für jede Position
 * (x, y, z) eine <em>Dichtefunktion</em> (DensityFunction): "Wie dicht ist es hier?" Die Antwort ist eine Zahl.
 * <ul>
 *   <li>Zahl größer als 0 = hier ist ein Block (Stein)</li>
 *   <li>Zahl kleiner oder gleich 0 = hier ist Luft</li>
 * </ul>
 * Die Funktionen werden wie Formeln aus kleineren Teilen zusammengebaut: {@code add} (plus), {@code mul} (mal),
 * {@code min}/{@code max}, {@code clamp} (auf einen Bereich begrenzen), {@code abs} (Betrag) und so weiter.
 *
 * <p><b>Noise</b> (Rauschen) ist eine glatte Zufallslandschaft: Nachbarpunkte haben ähnliche Werte, weit entfernte
 * nicht. Typischerweise liegen die Werte zwischen -1 und 1. Daraus entstehen Hügel, Inseln, Flüsse und die
 * Verteilung der Biome. Jede Welt hat einen anderen Seed, daher sieht jedes Rauschen pro Welt anders aus.
 *
 * <p><b>Wichtig:</b> Diese Klasse baut nur die Formeln. Eingebaut werden sie in {@link PhaseNoiseSettings}.
 */
@UtilityClass
public class PhaseDensityFunctions {
    /**
     * Höhe (y) der flachen Oberseite der Inseln. Die Welt geht von y=0 bis y=256.
     */
    public static final int TOP_Y = 140;
    /**
     * Wie viele Blöcke das Flussbett unter {@link #TOP_Y} liegt.
     */
    public static final int RIVER_DEPTH = 8;
    /**
     * Bis zu dieser Höhe wird ein Fluss mit Liquid Time gefüllt (siehe TimeRiverFeature). Etwas unter dem Ufer,
     * damit die Flüssigkeit im Bett bleibt und nicht überläuft.
     */
    public static final int RIVER_FLUID_Y = TOP_Y - 4;

    /**
     * Ab diesem Wert des "continents"-Rauschens gibt es eine Insel. Niedriger = mehr Land, kleinere Lücken (Void)
     * zwischen den Inseln. Zum Vergleich: In der Overworld liegt die Grenze Land/Ozean bei etwa -0.19.
     */
    private static final double LAND_THRESHOLD = -0.45;
    /**
     * Dicke einer Insel genau am Rand, in Blöcken.
     */
    private static final double EDGE_THICKNESS = 20.0;
    /**
     * Streckfaktor des Temperatur- und Feuchtigkeitsrauschens. Vanilla nutzt 0.25. Höher = kleinere Biome
     * (und damit auch kleinere Abstände zwischen verschiedenen Biomen).
     */
    private static final double CLIMATE_SCALE = 1.0;
    /**
     * Die Randdicke schwankt um bis zu so viele Blöcke nach oben und unten, damit nicht jeder Rand gleich aussieht.
     */
    private static final double EDGE_THICKNESS_VARIATION = 12.0;
    /**
     * Dünner als das wird eine Insel nie, egal was das Rauschen sagt.
     */
    private static final double MIN_THICKNESS = 8.0;
    /**
     * Wie weit das Rauschen die Küstenlinie verschieben darf (in Einheiten des continents-Rauschens).
     * Macht die Küste unregelmäßiger.
     */
    private static final double SHORE_VARIATION = 0.04;
    /**
     * Zusätzliche Dicke in der Inselmitte, in Blöcken. Sie wird bei {@link #FULL_THICKNESS_INLAND} erreicht.
     * Das ergibt die kegelförmige Unterseite der Inseln.
     */
    private static final double CENTER_EXTRA_THICKNESS = 100.0;
    /**
     * Wie weit im Landesinneren (in Rauschen-Einheiten) die volle Dicke erreicht ist. Kleiner = steilerer Kegel.
     */
    private static final double FULL_THICKNESS_INLAND = 0.35;
    /**
     * Wie schnell der Inselrand seitlich abfällt. Höher = steilere Klippen.
     */
    private static final double EDGE_STEEPNESS = 20.0;
    /**
     * Eine Dichte-Einheit entspricht so vielen Blöcken Abstand zur Ober- bzw. Unterseite. Nur eine Umrechnung,
     * damit die Zahlen im sinnvollen Bereich bleiben.
     */
    private static final double BLOCKS_PER_DENSITY = 16.0;
    /**
     * Wie stark das 3D-Rauschen die Oberflächen verbiegt. Höher = zerklüfteter, 0 = spiegelglatt.
     */
    private static final double ROUGHNESS = 0.4;

    /**
     * Flüsse verlaufen dort, wo das "ridges"-Rauschen nahe 0 ist. Genau dort legt die Biomquelle auch das
     * Time-Rivers-Biom hin (weirdness zwischen -0.05 und 0.05, siehe {@link PhaseDimensions}). Das Flussbett hat
     * bis {@link #RIVER_BED_HALF_WIDTH} volle Tiefe und steigt innerhalb von {@link #RIVER_BANK_WIDTH} zum Ufer
     * an, damit der ganze Graben innerhalb des Bioms liegt.
     */
    private static final double RIVER_BED_HALF_WIDTH = 0.03;
    private static final double RIVER_BANK_WIDTH = 0.02;

    /**
     * Die glatte Form der Inseln, noch ohne Rauheit: flache Oberseite, Unterseite als Kegel, seitlicher Rand und
     * ein Graben für die Flüsse. Das große, langsame "continents"-Rauschen bestimmt, wo Inseln sind. Deshalb
     * sind sie sehr groß.
     *
     * @param continents     großes, langsames Rauschen: hoch = Land, niedrig = Void (kommt aus der Overworld)
     * @param ridges         Rauschen, dessen Nullstellen die Flussläufe sind (kommt aus der Overworld)
     * @param variationNoise kleines Rauschen für Variation bei Küste und Randdicke
     */
    public static DensityFunction islandShape(DensityFunction continents, DensityFunction ridges,
            Holder<NormalNoise.NoiseParameters> variationNoise) {
        // Die Blockhöhe selbst als Funktion: ihr Wert ist einfach y. (yClampedGradient bildet einen y-Bereich
        // linear auf einen Wertebereich ab; hier 1:1, also Wert = y.)
        DensityFunction y = DensityFunctions.yClampedGradient(PhaseDimensionTypes.MIN_Y,
                PhaseDimensionTypes.MIN_Y + PhaseDimensionTypes.HEIGHT, PhaseDimensionTypes.MIN_Y,
                PhaseDimensionTypes.MIN_Y + (double) PhaseDimensionTypes.HEIGHT);

        // Zwei flache Rauschen (y-Skalierung 0, ändern sich also nur in x/z) mit unterschiedlicher Größe:
        // ein langsames für die Dicke, ein feineres für die Küste. Der Zahlenwert ist der Streckfaktor in x/z.
        DensityFunction slowVariation = DensityFunctions.noise(variationNoise, 0.5, 0.0);
        DensityFunction fineVariation = DensityFunctions.noise(variationNoise, 1.5, 0.0);

        // "inland" ist größer als 0 auf einer Insel und kleiner als 0 im Void. Es wächst Richtung Inselmitte.
        // Das feine Rauschen wackelt an der Küstenlinie, damit sie nicht so glatt ist wie "continents" allein.
        DensityFunction inland = DensityFunctions.add(
                DensityFunctions.add(continents, DensityFunctions.constant(-LAND_THRESHOLD)),
                DensityFunctions.mul(fineVariation, DensityFunctions.constant(SHORE_VARIATION)));

        // Dicke der Insel: je weiter im Landesinneren, desto dicker (Kegel). Das langsame Rauschen sorgt dafür,
        // dass die Randdicke von Ort zu Ort verschieden ist. max(...) verhindert, dass es zu dünn wird.
        DensityFunction thickness = DensityFunctions.max(
                DensityFunctions.constant(MIN_THICKNESS),
                DensityFunctions.add(
                        DensityFunctions.add(
                                DensityFunctions.constant(EDGE_THICKNESS),
                                DensityFunctions.mul(slowVariation,
                                        DensityFunctions.constant(EDGE_THICKNESS_VARIATION))),
                        DensityFunctions.mul(inland.clamp(0.0, FULL_THICKNESS_INLAND),
                                DensityFunctions.constant(CENTER_EXTRA_THICKNESS / FULL_THICKNESS_INLAND))));

        // Fluss: 1 mitten im Fluss, 0 außerhalb, dazwischen eine kurze Rampe (das Ufer). ridges.abs() ist der
        // Abstand zur Nullstelle des Rauschens, also zur Flussmitte.
        DensityFunction river = DensityFunctions.mul(
                DensityFunctions.add(ridges.abs(),
                        DensityFunctions.constant(-(RIVER_BED_HALF_WIDTH + RIVER_BANK_WIDTH))),
                DensityFunctions.constant(-1.0 / RIVER_BANK_WIDTH)).clamp(0.0, 1.0);

        // Oberfläche oben = TOP_Y, im Fluss um RIVER_DEPTH tiefer (der Graben).
        DensityFunction topSurface = DensityFunctions.add(DensityFunctions.constant(TOP_Y),
                DensityFunctions.mul(river, DensityFunctions.constant(-RIVER_DEPTH)));
        // Abstand nach oben: positiv, solange y unter der Oberfläche liegt.
        DensityFunction distanceToTop = DensityFunctions.add(topSurface,
                DensityFunctions.mul(y, DensityFunctions.constant(-1.0)));
        // Abstand nach unten: positiv, solange y über der Unterseite liegt (Unterseite = TOP_Y - Dicke).
        DensityFunction distanceToBottom = DensityFunctions.add(DensityFunctions.add(y, thickness),
                DensityFunctions.constant(-TOP_Y));
        // Fest ist es dort, wo beide Abstände positiv sind, also das kleinere der beiden > 0 ist.
        DensityFunction vertical = DensityFunctions.mul(DensityFunctions.min(distanceToTop, distanceToBottom),
                DensityFunctions.constant(1.0 / BLOCKS_PER_DENSITY));

        // Seitliche Begrenzung: nur dort fest, wo "inland" > 0 ist (auf der Insel). Der Faktor macht den Rand steil.
        DensityFunction horizontal = DensityFunctions.mul(inland, DensityFunctions.constant(EDGE_STEEPNESS));

        // Fest nur, wo beides positiv ist: zwischen Ober- und Unterseite UND auf der Insel.
        return DensityFunctions.min(vertical, horizontal);
    }

    /**
     * Ein Klima-Rauschen (Temperatur oder Feuchtigkeit) für die Biomquelle. Welche Biome wo liegen, hängt von
     * diesen beiden Werten ab (siehe {@link PhaseDimensions}). Vanilla streckt diese Rauschen mit
     * dem Faktor 0.25, wodurch Biome mehrere tausend Blöcke breit werden. Ein größerer Faktor = kleinere Biome.
     *
     * @param shiftNoise das Vanilla-"shift"-Rauschen. Es verschiebt die Positionen leicht, damit Biomgrenzen
     *                   nicht gerade, sondern ausgefranst verlaufen
     * @param noise      das Rauschen, das die eigentlichen Werte liefert
     */
    public static DensityFunction climate(Holder<NormalNoise.NoiseParameters> shiftNoise,
            Holder<NormalNoise.NoiseParameters> noise) {
        // flatCache/cache2d: nur ein Zwischenspeicher, damit der Wert pro Spalte nicht mehrfach berechnet wird.
        DensityFunction shiftX = DensityFunctions.flatCache(DensityFunctions.cache2d(DensityFunctions.shiftA(shiftNoise)));
        DensityFunction shiftZ = DensityFunctions.flatCache(DensityFunctions.cache2d(DensityFunctions.shiftB(shiftNoise)));
        return DensityFunctions.shiftedNoise2d(shiftX, shiftZ, CLIMATE_SCALE, noise);
    }

    /**
     * Die Inselform plus 3D-Rauschen, damit die Oberflächen nicht perfekt glatt sind (Beulen und Dellen).
     *
     * <p>{@code interpolated} ist eine Geschwindigkeitsoptimierung: Das Spiel rechnet die Funktion nur an den
     * Ecken von 8x4x8-Blöcke großen Zellen aus und mischt dazwischen. Das ist viel schneller und für
     * glattes Gelände unsichtbar.
     */
    public static DensityFunction withRoughness(DensityFunction shape, Holder<NormalNoise.NoiseParameters> noise) {
        DensityFunction roughness = DensityFunctions.mul(DensityFunctions.noise(noise, 0.5, 0.5),
                DensityFunctions.constant(ROUGHNESS));
        return DensityFunctions.interpolated(DensityFunctions.add(shape, roughness));
    }
}
