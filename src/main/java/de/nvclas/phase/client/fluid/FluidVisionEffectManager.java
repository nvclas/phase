package de.nvclas.phase.client.fluid;

import de.nvclas.phase.Phase;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Client-side state and rendering helpers for fluid vision effects (fog fade, exposure, FOV, overlay).
 */
@EventBusSubscriber(modid = Phase.MODID, value = Dist.CLIENT)
@UtilityClass
public class FluidVisionEffectManager {
    // Exposure timing copied from vanilla water (LocalPlayer#getWaterVision): the first 100 ticks inside reach 60 %
    // of the full effect, the remaining 40 % take until tick 600. Outside, the counter drops 10 ticks per tick.
    private static final int EXPOSURE_QUICK_TICKS = 100;
    private static final int EXPOSURE_FULL_TICKS = 600;
    private static final int EXPOSURE_DECAY_PER_TICK = 10;

    private static final Map<FluidVisionEffect, State> states = new HashMap<>();

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean inGame = minecraft.player != null && minecraft.level != null;

        for (FluidVisionEffect effect : ClientFluidVisuals.effects()) {
            State state = states.computeIfAbsent(effect, key -> new State());
            state.previousFogTicks = state.fogTicks;
            state.previousExposureTicks = state.exposureTicks;

            if (!inGame) {
                state.fogTicks = 0;
                state.exposureTicks = 0;
                state.previousFogTicks = 0;
                state.previousExposureTicks = 0;
                continue;
            }

            Camera camera = minecraft.gameRenderer.getMainCamera();
            if (effect.isCameraIn(camera, minecraft.level)) {
                state.fogTicks = Math.min(state.fogTicks + 1, effect.fog().totalTicks());
                state.exposureTicks = Math.min(state.exposureTicks + 1, EXPOSURE_FULL_TICKS);
            } else {
                state.fogTicks = 0;
                state.exposureTicks = Math.max(state.exposureTicks - EXPOSURE_DECAY_PER_TICK, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        // Scale the zoom with the "FOV Effects" accessibility setting, like vanilla does for water (0% = no zoom).
        double effectScale = Minecraft.getInstance().options.fovEffectScale().get();
        findEffect(event.getCamera()).ifPresent(effect -> event.setFOV(
                event.getFOV() * Mth.lerp(effectScale, 1.0, effect.fovMultiplier())));
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.cameraEntity == null) {
            return;
        }

        Camera camera = minecraft.gameRenderer.getMainCamera();
        Optional<FluidVisionEffect> effect = findEffect(camera);

        if (effect.isEmpty()) {
            return;
        }

        GuiGraphics guiGraphics = event.getGuiGraphics();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();

        guiGraphics.fill(0, 0, width, height, effect.get().overlayColor());
    }

    public static float getFogEnd(FluidVisionEffect effect, float partialTick) {
        State state = states.get(effect);
        float ticks = state == null ? 0f : Mth.lerp(partialTick, state.previousFogTicks, state.fogTicks);
        return effect.fog().endDistance(ticks);
    }

    /**
     * Fog color including the "eyes adjusting" exposure, modelled after vanilla water in {@code FogRenderer}: the
     * color is scaled up until its brightest channel reaches 1.0, blended in by the exposure (0 to 1).
     */
    public static Vector3f getFogColor(FluidVisionEffect effect, float partialTick) {
        Vector3f color = new Vector3f(effect.fog().color());
        float exposure = getExposure(effect, partialTick);

        if (exposure > 0f && color.x > 0f && color.y > 0f && color.z > 0f) {
            float maxScale = Math.min(1f / color.x, Math.min(1f / color.y, 1f / color.z));
            color.mul(1f - exposure + maxScale * exposure);
        }
        return color;
    }

    private static float getExposure(FluidVisionEffect effect, float partialTick) {
        State state = states.get(effect);
        if (state == null) {
            return 0f;
        }

        float ticks = Mth.lerp(partialTick, (float) state.previousExposureTicks, (float) state.exposureTicks);
        float quick = Mth.clamp(ticks / EXPOSURE_QUICK_TICKS, 0f, 1f);
        float slow = Mth.clamp((ticks - EXPOSURE_QUICK_TICKS) / (EXPOSURE_FULL_TICKS - EXPOSURE_QUICK_TICKS), 0f, 1f);
        return quick * 0.6f + slow * 0.4f;
    }

    private static Optional<FluidVisionEffect> findEffect(Camera camera) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level == null) {
            return Optional.empty();
        }

        return ClientFluidVisuals.effects()
                .stream()
                .filter(effect -> effect.isCameraIn(camera, minecraft.level))
                .findFirst();
    }

    /**
     * Tick counters of one effect. The previous values are kept so rendering can interpolate between ticks.
     */
    private static final class State {
        private int fogTicks;
        private int previousFogTicks;
        private int exposureTicks;
        private int previousExposureTicks;
    }
}
