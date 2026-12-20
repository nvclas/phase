package de.nvclas.phase.worldgen;

import de.nvclas.phase.Phase;
import lombok.experimental.UtilityClass;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.Carvers;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * DIE BIOME VON "THE PHASE".
 *
 * <p>Ein Biom bestimmt in Minecraft <b>nicht</b> die Form des Geländes (die kommt aus den Dichtefunktionen,
 * siehe {@link PhaseDensityFunctions}). Ein Biom legt fest:
 * <ul>
 *   <li>das Aussehen: Gras-, Laub-, Nebelfarbe, Partikel in der Luft</li>
 *   <li>welche <b>Features</b> dort erzeugt werden (Bäume, Gras, eigene Strukturen wie Würfel oder Flüsse)</li>
 *   <li>welche <b>Carver</b> dort Höhlen/Schluchten graben</li>
 *   <li>welche Mobs spawnen (bei uns keine)</li>
 * </ul>
 * Welches Biom wo liegt, entscheidet die Biomquelle in {@link PhaseDimensions}. Welche Blöcke den Boden bilden
 * (z.B. magenta Beton in Static Fields), entscheiden die Oberflächenregeln in {@link PhaseNoiseSettings}.
 *
 * <p><b>ANLEITUNG: EIN EIGENES BIOM HINZUFÜGEN</b>
 * <ol>
 *   <li>Unten oben einen Schlüssel anlegen: {@code public static final ResourceKey<Biome> MEIN_BIOM = key("mein_biom");}
 *       (nur Kleinbuchstaben und Unterstriche).</li>
 *   <li>In {@link #bootstrap} ein {@code context.register(MEIN_BIOM, biome(...))} schreiben. Die vier Hex-Zahlen
 *       sind Farben (siehe {@code biome(...)} unten), danach optional Partikel, dann die Features.</li>
 *   <li>In {@link PhaseDimensions#biomeSource} eine {@code entry(...)}-Zeile ergänzen, damit das Biom
 *       irgendwo in der Welt vorkommt.</li>
 *   <li>Optional: eigene Bodenblöcke in {@link PhaseNoiseSettings#surfaceRule}, eigene Features in
 *       {@link PhaseFeatureKeys}, eigene Schluchten in {@link PhaseCarvers}.</li>
 *   <li>Datagen laufen lassen (Run-Konfiguration "Phase: Data"), damit die JSON-Dateien entstehen.
 *       Neue Welt oder Dimension-Ordner löschen, sonst kennt die alte Welt das Biom nicht.</li>
 * </ol>
 */
@UtilityClass
public class PhaseBiomes {
    public static final ResourceKey<Biome> FRACTURED_PLAINS = key("fractured_plains");
    public static final ResourceKey<Biome> PULSING_WOODS = key("pulsing_woods");
    public static final ResourceKey<Biome> TIME_RIVERS = key("time_rivers");
    public static final ResourceKey<Biome> STATIC_FIELDS = key("static_fields");
    public static final ResourceKey<Biome> THE_TEAR = key("the_tear");
    public static final ResourceKey<Biome> CORRUPTED_CHUNKS = key("corrupted_chunks");

    /**
     * Erzeugt den Schlüssel (die Adresse) eines Bioms: "phase:name". Mit dem Schlüssel verweisen andere Stellen
     * auf das Biom, ohne dass es schon existieren muss.
     */
    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Phase.MODID, name));
    }

    /**
     * Registriert alle Biome. Läuft beim Datagen. Die beiden "Getter" sind Nachschlagewerke für Features und
     * Carver, die schon vorher registriert wurden und die wir den Biomen zuweisen.
     */
    public static void bootstrap(BootstrapContext<Biome> context) {
        HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
        HolderGetter<ConfiguredWorldCarver<?>> carvers = context.lookup(Registries.CONFIGURED_CARVER);

        // Ein gewöhnliches Biom: Ebenen mit wenigen Bäumen und Gras. Die Features sind fertige Vanilla-Features.
        // "VEGETAL_DECORATION" ist die Bauphase für Pflanzen (siehe GenerationStep): Bäume und Gras kommen
        // nach dem Gelände.
        context.register(FRACTURED_PLAINS, biome(placedFeatures, carvers,
                0x9A8CC4, 0xC9C0E0, 0x7FB5A6, 0x5E8F86,
                features -> {
                    features.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                            VegetationPlacements.TREES_PLAINS);
                    features.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                            VegetationPlacements.PATCH_GRASS_PLAIN);
                }));

        context.register(PULSING_WOODS, biome(placedFeatures, carvers,
                0x7A6BB0, 0xA79BC9, 0x6A5FA8, 0x7B5CD6,
                features -> {
                    features.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                            VegetationPlacements.TREES_BIRCH_AND_OAK);
                    features.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                            VegetationPlacements.PATCH_GRASS_FOREST);
                }));

        // No vegetation: the river banks belong to the neighbouring biomes. The trench is dug by the terrain
        // generator, the feature pours Liquid Time into it. LAKES runs early, before vegetation and decorations.
        context.register(TIME_RIVERS, biome(placedFeatures, carvers,
                0xB5C9E8, 0xE3EEF9, 0x8FB8C2, 0x8FB8C2,
                features -> features.addFeature(GenerationStep.Decoration.LAKES,
                        PhaseFeatureKeys.TIME_RIVER_PLACED)));

        // The ground pattern is made by the surface rules (see PhaseNoiseSettings), the cubes by a feature.
        context.register(STATIC_FIELDS, biome(placedFeatures, carvers,
                0x3A1060, 0xC9C0E0, 0x7B2D8E, 0x7B2D8E,
                new AmbientParticleSettings(ParticleTypes.ELECTRIC_SPARK, 0.004F),
                features -> features.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                        PhaseFeatureKeys.GLITCH_CUBE_PLACED)));

        // The rifts come from a canyon carver (see PhaseCarvers), the ground from the surface rules.
        context.register(THE_TEAR, biome(placedFeatures, carvers,
                0x120824, 0x2A1245, 0x4B2A6B, 0x4B2A6B,
                new AmbientParticleSettings(ParticleTypes.REVERSE_PORTAL, 0.02F),
                features -> features.addCarver(GenerationStep.Carving.AIR, PhaseCarvers.TEAR)));

        // Die Glitches (fehlende, verschobene Chunks ...) macht der Chunk-Generator (siehe PhaseChunkGenerator),
        // der dieses Biom am Schlüssel erkennt. Hier steht nur das Aussehen: Asche in der Luft und ein paar
        // Bäume, an denen man gut sieht, wie Chunks verschoben oder abgeschnitten werden.
        context.register(CORRUPTED_CHUNKS, biome(placedFeatures, carvers,
                0x2C2C3A, 0x8E8EA3, 0x6E7F7A, 0x55655F,
                new AmbientParticleSettings(ParticleTypes.WHITE_ASH, 0.03F),
                features -> features.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                        VegetationPlacements.TREES_PLAINS)));
    }

    /**
     * Kurzform ohne Partikel, siehe die ausführliche Variante darunter.
     */
    private static Biome biome(HolderGetter<PlacedFeature> placedFeatures,
            HolderGetter<ConfiguredWorldCarver<?>> carvers, int skyColor, int fogColor, int grassColor,
            int foliageColor, Consumer<BiomeGenerationSettings.Builder> features) {
        return biome(placedFeatures, carvers, skyColor, fogColor, grassColor, foliageColor, null, features);
    }

    /**
     * Baut ein Biom. Alle unsere Biome haben bis auf Farben, Partikel und Features dieselben Werte, deshalb
     * gibt es diese Hilfsmethode.
     *
     * @param skyColor     Himmelsfarbe als Hex-Zahl 0xRRGGBB (unsere Dimension zeichnet einen eigenen Himmel,
     *                     der Wert wirkt daher kaum)
     * @param fogColor     Nebelfarbe, ebenfalls 0xRRGGBB
     * @param grassColor   Farbe, in die Gras (und Pulsing Grass) in diesem Biom eingefärbt wird
     * @param foliageColor Farbe von Laub (Blätter von Bäumen)
     * @param particles    Partikel, die dauernd in der Luft schweben (z.B. Funken), oder {@code null} für keine.
     *                     Parameter: Partikelart und Wahrscheinlichkeit pro Tick (klein = selten)
     * @param features     Hier hängst du Features (Bäume, Gras, eigene Strukturen) und Carver an. Die Methode
     *                     {@code addFeature(Bauphase, Feature)} sagt, in welcher Phase das Feature entsteht.
     */
    private static Biome biome(HolderGetter<PlacedFeature> placedFeatures,
            HolderGetter<ConfiguredWorldCarver<?>> carvers, int skyColor, int fogColor, int grassColor,
            int foliageColor, @Nullable AmbientParticleSettings particles,
            Consumer<BiomeGenerationSettings.Builder> features) {
        // "generation" sammelt, was in diesem Biom gebaut wird (Features, Carver).
        BiomeGenerationSettings.Builder generation = new BiomeGenerationSettings.Builder(placedFeatures, carvers);
        // Caves only. Vanilla's "default carvers and lakes" would also add lakes filled with water.
        generation.addCarver(GenerationStep.Carving.AIR, Carvers.CAVE);
        generation.addCarver(GenerationStep.Carving.AIR, Carvers.CAVE_EXTRA_UNDERGROUND);
        features.accept(generation);

        // "effects": das Aussehen. Wasserfarben sind Vanilla-Werte, wir haben nur Liquid Time statt Wasser.
        BiomeSpecialEffects.Builder effects = new BiomeSpecialEffects.Builder()
                .skyColor(skyColor)
                .fogColor(fogColor)
                .grassColorOverride(grassColor)
                .foliageColorOverride(foliageColor)
                .waterColor(0x3F76E4)
                .waterFogColor(0x050533);
        if (particles != null) {
            effects.ambientParticle(particles);
        }

        // temperature/downfall hier sind die Vanilla-Werte des Bioms (Gras-Färbung, Schnee, Regen). Sie haben
        // nichts mit unseren Klimawerten der Biomquelle zu tun. Mobs: Leere Liste = keine natürlichen Mobs.
        return new Biome.BiomeBuilder()
                .hasPrecipitation(true)
                .temperature(0.5F)
                .downfall(0.5F)
                .specialEffects(effects.build())
                .mobSpawnSettings(new MobSpawnSettings.Builder().build())
                .generationSettings(generation.build())
                .build();
    }
}
