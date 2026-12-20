package de.nvclas.phase.client.sounds;

import de.nvclas.phase.registries.PhaseSounds;
import de.nvclas.phase.registries.fluids.PhaseFluidTypes;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Looping ambient sound that follows the player and fades in while the player's eyes are inside Liquid Time and
 * out (twice as fast) afterwards.
 */
public class LiquidTimeAmbientSound extends AbstractTickableSoundInstance {
    private static final float MAX_VOLUME = 0.1f;
    private static final int MAX_FADE = 40;

    private final LocalPlayer player;
    private int fade;

    public LiquidTimeAmbientSound(LocalPlayer player) {
        super(PhaseSounds.LIQUID_TIME_AMBIENT.get(), SoundSource.AMBIENT, RandomSource.create());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0f;
    }

    /**
     * Without this, the sound engine would refuse to start a sound whose volume is exactly 0.
     */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (this.player.isRemoved()) {
            this.stop();
            return;
        }

        boolean inLiquidTime = this.player.isEyeInFluidType(PhaseFluidTypes.LIQUID_TIME.get());
        this.fade = Mth.clamp(this.fade + (inLiquidTime ? 1 : -2), 0, MAX_FADE);
        this.volume = MAX_VOLUME * (this.fade / (float) MAX_FADE);

        this.x = this.player.getX();
        this.y = this.player.getY();
        this.z = this.player.getZ();

        if (this.fade == 0 && !inLiquidTime) {
            this.stop();
        }
    }
}
