package de.nvclas.phase.client.fluid;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Fog while the camera is inside a fluid. The fog starts out dense and clears up over time (like eyes adjusting
 * underwater): it stays at {@code denseEnd} for {@code delayTicks}, then moves to {@code clearEnd} over
 * {@code fadeTicks}.
 *
 * @param start      distance at which the fog begins
 * @param denseEnd   fog end distance right after entering the fluid
 * @param clearEnd   fog end distance once the fog has cleared
 * @param delayTicks ticks before the fog starts to clear
 * @param fadeTicks  ticks the clearing takes
 * @param color      base fog color (RGB, 0 to 1)
 */
public record FogSettings(float start, float denseEnd, float clearEnd, int delayTicks, int fadeTicks,
                          Vector3f color) {

    /**
     * Ticks after which the fog is fully cleared.
     */
    public int totalTicks() {
        return delayTicks + fadeTicks;
    }

    /**
     * Fog end distance after the camera has been inside the fluid for {@code ticks} ticks.
     */
    public float endDistance(float ticks) {
        if (fadeTicks <= 0) {
            return clearEnd;
        }
        float progress = Mth.clamp((ticks - delayTicks) / fadeTicks, 0f, 1f);
        return Mth.lerp(progress, denseEnd, clearEnd);
    }
}
