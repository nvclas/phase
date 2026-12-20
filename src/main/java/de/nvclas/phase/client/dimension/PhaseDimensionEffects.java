package de.nvclas.phase.client.dimension;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * HIMMEL UND NEBEL VON "THE PHASE" (nur auf dem Client, also in der Anzeige; der Server hat damit nichts zu tun).
 *
 * <p>Keine Sonne, Mond, Sterne oder Wolken, nur ein dunkles Lila. Es ist zugleich die Nebelfarbe, sodass die Welt
 * in der Ferne in dasselbe Lila übergeht. Das Spiel kennt diese Klasse über den Namen {@code phase:the_phase}:
 * Der Dimensionstyp ({@code PhaseDimensionTypes.EFFECTS_ID}) nennt den Namen, und {@code ClientEventListeners}
 * ordnet ihm diese Klasse zu.
 */
public class PhaseDimensionEffects extends DimensionSpecialEffects {
    /**
     * Die Farbe als Hex-Zahl 0xRRGGBB (hier: sehr dunkles Violett).
     */
    private static final Vec3 SKY_AND_FOG_COLOR = Vec3.fromRGB24(0x24103F);

    public PhaseDimensionEffects() {
        // Die Parameter der Reihe nach:
        //  Float.NaN        = Wolkenhöhe. "Keine Zahl" bedeutet: es gibt keine Wolken.
        //  true             = hasGround (die Dimension hat einen Boden, wie die Overworld)
        //  SkyType.NONE     = kein Himmelsdom: Sonne, Mond und Sterne fehlen, der Hintergrund zeigt die Nebelfarbe
        //  false            = forceBrightLightmap (der Nether erzwingt helles Licht, wir nicht)
        //  false            = constantAmbientLight (gleichmäßige Beleuchtung ohne Schatten-Richtung, wir nicht)
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    /**
     * Vanilla darkens the biome fog color depending on the time of day; at night that would be almost black. We
     * ignore the incoming color and always return our own.
     */
    @Override
    public @NotNull Vec3 getBrightnessDependentFogColor(@NotNull Vec3 fogColor, float brightness) {
        return SKY_AND_FOG_COLOR;
    }

    /**
     * Gibt an, ob an einer Stelle zusätzlicher dichter Nebel liegt (wie im Nether). Bei uns nie.
     */
    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }
}
