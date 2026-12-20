package de.nvclas.phase.worldgen;

import de.nvclas.phase.Phase;
import lombok.experimental.UtilityClass;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.dimension.DimensionType;

import java.util.OptionalLong;

/**
 * DER DIMENSIONSTYP: die Grundregeln der Dimension (Höhe, Licht, Tageszeit, ob Betten funktionieren ...).
 * Er sagt nichts darüber, wie die Welt <em>aussieht</em> (das macht der Chunk-Generator, siehe
 * {@link PhaseDimensions}), sondern nur, nach welchen Regeln sie funktioniert. Vanilla-Beispiele: Overworld,
 * Nether und End haben jeweils einen eigenen Typ.
 */
@UtilityClass
public class PhaseDimensionTypes {
    /**
     * Schlüssel (Adresse) des Typs: "phase:the_phase".
     */
    public static final ResourceKey<DimensionType> THE_PHASE = ResourceKey.create(Registries.DIMENSION_TYPE,
            ResourceLocation.fromNamespaceAndPath(Phase.MODID, "the_phase"));

    /**
     * Id of the client-side sky and fog rendering. It is only a name here; the client registers the actual
     * implementation under this id (see {@code PhaseDimensionEffects}). Keeping the id in common code means the
     * server never has to load client classes.
     */
    public static final ResourceLocation EFFECTS_ID = ResourceLocation.fromNamespaceAndPath(Phase.MODID,
            "the_phase");

    /**
     * Tiefster Block der Dimension. Wir haben keinen Bedrock-Boden, da unten Void ist.
     */
    public static final int MIN_Y = 0;
    /**
     * Anzahl der Blockebenen (also reicht die Welt von y=0 bis y=255). Muss ein Vielfaches von 16 sein.
     */
    public static final int HEIGHT = 256;

    /**
     * Registriert den Typ (läuft beim Datagen). Die Parameter stehen in der Reihenfolge des Konstruktors, die
     * Kommentare an den Zeilen erklären jeden.
     */
    public static void bootstrap(BootstrapContext<DimensionType> context) {
        context.register(THE_PHASE, new DimensionType(
                OptionalLong.of(18000), // fixed time: midnight, so it is night all the time
                true,                   // has skylight
                false,                  // has ceiling
                false,                  // ultrawarm
                true,                   // natural (compasses and clocks work, nether portals can spawn pigmen)
                1.0,                    // coordinate scale (relevant for nether-style portal travel)
                true,                   // beds work
                false,                  // respawn anchors work
                MIN_Y,                  // min y: islands float in the void, no need for the overworld's -64
                HEIGHT,                 // height (must be a multiple of 16)
                HEIGHT,                 // logical height (how high chorus fruit / portals can go)
                BlockTags.INFINIBURN_OVERWORLD, // Blöcke, auf denen Feuer ewig brennt (wie in der Overworld)
                EFFECTS_ID,             // Name des Himmels-/Nebel-Renderers (siehe oben)
                0.1F,                   // ambient light: a little above 0 so the night is dark but playable
                // Monster-Regeln: nicht "piglin safe", keine Raids, Monster-Lichtlevel 0-7, Blocklicht-Grenze 0
                new DimensionType.MonsterSettings(false, false, UniformInt.of(0, 7), 0)));
    }
}
