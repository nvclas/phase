package de.nvclas.phase.registries;

import com.mojang.serialization.MapCodec;
import de.nvclas.phase.Phase;
import de.nvclas.phase.worldgen.PhaseChunkGenerator;
import lombok.experimental.UtilityClass;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Types of chunk generators. In JSON a dimension names its generator by type ({@code "type": "phase:the_phase"});
 * the game finds the matching codec here. Without this registration the dimension could not be written or read.
 */
@UtilityClass
public class PhaseChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, Phase.MODID);

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<PhaseChunkGenerator>>
            THE_PHASE = CHUNK_GENERATORS.register("the_phase", () -> PhaseChunkGenerator.CODEC);

    /**
     * Wird von der Hauptklasse beim Mod-Start aufgerufen.
     */
    public static void register(IEventBus modEventBus) {
        CHUNK_GENERATORS.register(modEventBus);
    }
}
