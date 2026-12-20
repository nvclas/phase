package de.nvclas.phase.worldgen;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.PhaseFeatures;
import lombok.experimental.UtilityClass;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.List;

/**
 * FEATURES: Dinge, die auf das fertige Gelände gesetzt werden (Bäume, Gras, Flüsse, Würfel ...).
 *
 * <p>Ein Feature besteht aus <b>drei Schichten</b>. Das wirkt umständlich, erlaubt aber, denselben Code mit
 * verschiedenen Einstellungen und an verschiedenen Orten wiederzuverwenden:
 * <ol>
 *   <li><b>Feature-Typ</b> (Java-Code): weiß, <em>wie</em> etwas gebaut wird, z.B. "baue einen Würfel".
 *       Unsere liegen in {@code content/worldgen} und werden in {@code PhaseFeatures} registriert.</li>
 *   <li><b>Configured Feature</b>: der Typ plus Einstellungen (z.B. Größe). Unsere Typen brauchen keine
 *       ({@code NoneFeatureConfiguration}).</li>
 *   <li><b>Placed Feature</b>: das Configured Feature plus Regeln, <em>wo</em> es versucht wird (wie oft pro
 *       Chunk, in welcher Höhe ...). Nur das Placed Feature hängt man an ein Biom (siehe {@link PhaseBiomes}).</li>
 * </ol>
 * Hier stehen die Schlüssel (Adressen) und die Daten für Schicht 2 und 3.
 *
 * <p><b>Neues Feature hinzufügen:</b> Typ-Klasse schreiben, in {@code PhaseFeatures} registrieren, hier je einen
 * Schlüssel und einen Eintrag in {@link #bootstrapConfigured} und {@link #bootstrapPlaced} ergänzen, dann im
 * Biom mit {@code addFeature(...)} eintragen.
 */
@UtilityClass
public class PhaseFeatureKeys {
    public static final ResourceKey<ConfiguredFeature<?, ?>> TIME_RIVER_CONFIGURED = configured("time_river");
    public static final ResourceKey<PlacedFeature> TIME_RIVER_PLACED = placed("time_river");

    public static final ResourceKey<ConfiguredFeature<?, ?>> GLITCH_CUBE_CONFIGURED = configured("glitch_cube");
    public static final ResourceKey<PlacedFeature> GLITCH_CUBE_PLACED = placed("glitch_cube");

    /**
     * Hilfsmethode: Schlüssel eines Configured Features ("phase:name").
     */
    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(Phase.MODID, name));
    }

    /**
     * Hilfsmethode: Schlüssel eines Placed Features ("phase:name").
     */
    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(Phase.MODID, name));
    }

    /**
     * Schicht 2: Typ plus Einstellungen. {@code .get()} holt den registrierten Feature-Typ.
     */
    public static void bootstrapConfigured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(TIME_RIVER_CONFIGURED,
                new ConfiguredFeature<>(PhaseFeatures.TIME_RIVER.get(), NoneFeatureConfiguration.INSTANCE));
        context.register(GLITCH_CUBE_CONFIGURED,
                new ConfiguredFeature<>(PhaseFeatures.GLITCH_CUBE.get(), NoneFeatureConfiguration.INSTANCE));
    }

    /**
     * Schicht 3: Wo wird das Feature versucht? Jeder Eintrag der Liste ("Placement Modifier") nimmt eine
     * Position und macht daraus keine, eine oder mehrere neue Positionen.
     */
    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> configured = context.lookup(Registries.CONFIGURED_FEATURE);

        // No placement modifiers: it runs once per chunk and checks the biome itself.
        context.register(TIME_RIVER_PLACED, new PlacedFeature(configured.getOrThrow(TIME_RIVER_CONFIGURED), List.of()));

        // Die Modifier laufen der Reihe nach (hier mit den Parametern erklärt):
        //  CountPlacement.of(4)      -> 4 Versuche pro Chunk (die Position wird vervierfacht)
        //  InSquarePlacement.spread  -> jeder Versuch bekommt ein zufälliges x/z innerhalb des Chunks
        //  HeightRangePlacement      -> ein zufälliges y zwischen TOP_Y+5 und TOP_Y+50 (also in der Luft
        //                               über den Inseln, weil die Würfel schweben sollen)
        //  BiomeFilter.biome()       -> nur behalten, wenn das Biom an dieser Position dieses Feature hat
        context.register(GLITCH_CUBE_PLACED, new PlacedFeature(configured.getOrThrow(GLITCH_CUBE_CONFIGURED), List.of(
                CountPlacement.of(4),
                InSquarePlacement.spread(),
                HeightRangePlacement.uniform(VerticalAnchor.absolute(PhaseDensityFunctions.TOP_Y + 5),
                        VerticalAnchor.absolute(PhaseDensityFunctions.TOP_Y + 50)),
                BiomeFilter.biome())));
    }
}
