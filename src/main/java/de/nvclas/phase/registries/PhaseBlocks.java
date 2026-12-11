package de.nvclas.phase.registries;

import de.nvclas.phase.Phase;
import de.nvclas.phase.content.blocks.PulsingGrassBlock;
import lombok.experimental.UtilityClass;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import de.nvclas.phase.registries.fluids.PhaseFluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@UtilityClass
public class PhaseBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Phase.MODID);

    public static final DeferredBlock<Block> FRACTURED_STONE = register("fractured_stone", () -> new Block(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .sound(PhaseSounds.FRACTURED_STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(8.0F, 500.0F)));

    public static final DeferredBlock<Block> FRACTURED_COBBLESTONE = register("fractured_cobblestone",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .sound(PhaseSounds.FRACTURED_STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 2)
                    .strength(10.0F, 500.0F)));

    public static final DeferredBlock<Block> PULSING_GRASS = register("pulsing_grass", () -> new PulsingGrassBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .sound(PhaseSounds.PULSING_GRASS)
                    .randomTicks()
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 2)
                    .strength(1.2F)));

    public static final DeferredBlock<Block> PULSING_DIRT = register("pulsing_dirt", () -> new Block(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .sound(PhaseSounds.PULSING_DIRT)
                    .requiresCorrectToolForDrops()
                    .strength(1.0F)));

    // Fluid block: has no BlockItem, the player gets the fluid via the bucket item instead.
    public static final DeferredBlock<LiquidBlock> LIQUID_TIME = registerNoItem("liquid_time",
            () -> new LiquidBlock(PhaseFluids.LIQUID_TIME.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));

    /** Registers a block together with a simple BlockItem so it can be held and placed. */
    private static <T extends Block> DeferredBlock<T> register(String name, Supplier<T> blockSupplier) {
        DeferredBlock<T> block = BLOCKS.register(name, blockSupplier);
        PhaseItems.ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    /** Registers a block without an item (e.g. fluid blocks). */
    private static <T extends Block> DeferredBlock<T> registerNoItem(String name, Supplier<T> blockSupplier) {
        return BLOCKS.register(name, blockSupplier);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
