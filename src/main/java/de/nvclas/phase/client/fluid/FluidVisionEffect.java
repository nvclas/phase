package de.nvclas.phase.client.fluid;

import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.function.Supplier;

/**
 * Everything that makes the player see a fluid "from the inside": fog, screen overlay, zoom and the textures the
 * fluid is rendered with.
 *
 * @param fluidType     the fluid this effect belongs to
 * @param fovMultiplier field of view factor while inside (below 1 zooms in); scaled by the "FOV Effects" setting
 * @param overlayColor  ARGB color drawn over the whole screen while inside
 * @param tintColor     ARGB tint applied to the fluid textures
 */
public record FluidVisionEffect(Supplier<? extends FluidType> fluidType, double fovMultiplier, int overlayColor,
                                int tintColor, FogSettings fog, FluidTextures textures) {

    public boolean isCameraIn(Camera camera, Level level) {
        BlockPos cameraPos = BlockPos.containing(camera.getPosition());
        FluidState fluidState = level.getFluidState(cameraPos);

        if (fluidState.getFluidType() != fluidType.get()) {
            return false;
        }

        double cameraYInBlock = camera.getPosition().y - cameraPos.getY();
        return cameraYInBlock < fluidState.getHeight(level, cameraPos);
    }
}
