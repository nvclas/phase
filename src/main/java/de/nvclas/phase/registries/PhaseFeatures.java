package de.nvclas.phase.registries;

import de.nvclas.phase.Phase;
import de.nvclas.phase.content.worldgen.GlitchCubeFeature;
import de.nvclas.phase.content.worldgen.TimeRiverFeature;
import lombok.experimental.UtilityClass;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registriert die Feature-<em>Typen</em> (die Java-Klassen, die etwas bauen). Erst nach der Registrierung kennt
 * das Spiel sie. Die Configured und Placed Features, die diese Typen benutzen, sind dagegen Daten und stehen
 * in {@code PhaseFeatureKeys} (siehe dort die Erklärung der drei Schichten).
 *
 * <p>Ein DeferredRegister sammelt Einträge und trägt sie zum richtigen Zeitpunkt ins Spiel ein. Dasselbe
 * Prinzip wie bei Blöcken und Items.
 */
@UtilityClass
public class PhaseFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(BuiltInRegistries.FEATURE,
            Phase.MODID);

    public static final DeferredHolder<Feature<?>, TimeRiverFeature> TIME_RIVER = FEATURES.register("time_river",
            TimeRiverFeature::new);

    public static final DeferredHolder<Feature<?>, GlitchCubeFeature> GLITCH_CUBE = FEATURES.register("glitch_cube",
            GlitchCubeFeature::new);

    /**
     * Wird von der Hauptklasse beim Mod-Start aufgerufen.
     */
    public static void register(IEventBus modEventBus) {
        FEATURES.register(modEventBus);
    }
}
