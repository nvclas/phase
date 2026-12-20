package de.nvclas.phase.content.blocks;

import de.nvclas.phase.registries.PhaseBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;
import org.jetbrains.annotations.NotNull;

/**
 * Spreading grass block, modelled after vanilla {@code SpreadingSnowyDirtBlock}. Differences: it turns into
 * Pulsing Dirt when covered, and it spreads only where the light level is low (vanilla grass needs light).
 */
public class PulsingGrassBlock extends Block {
    private static final int MAX_SPREAD_LIGHT = 9;
    private static final int SPREAD_ATTEMPTS = 4;

    public PulsingGrassBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /**
     * Whether the block above lets enough light through for the grass to survive (otherwise it turns to dirt).
     */
    private static boolean isNotSmothered(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);

        // A single snow layer is thin enough not to smother the grass.
        if (aboveState.is(Blocks.SNOW) && aboveState.getValue(SnowLayerBlock.LAYERS) == 1) {
            return true;
        }
        // A full block of fluid on top smothers it.
        if (aboveState.getFluidState().getAmount() == 8) {
            return false;
        }

        int lightBlocked = LightEngine.getLightBlockInto(level, state, pos, aboveState, above, Direction.UP,
                aboveState.getLightBlock(level, above));
        return lightBlocked < level.getMaxLightLevel();
    }

    private static boolean canSpreadTo(BlockState state, LevelReader level, BlockPos pos) {
        return isNotSmothered(state, level, pos) && !level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    protected void randomTick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos,
            @NotNull RandomSource random) {
        if (!isNotSmothered(state, level, pos)) {
            // Only change blocks if the surroundings are loaded, otherwise the light check above may be wrong.
            if (level.isAreaLoaded(pos, 1)) {
                level.setBlockAndUpdate(pos, PhaseBlocks.PULSING_DIRT.get().defaultBlockState());
            }
            return;
        }

        if (!level.isAreaLoaded(pos, 3) || level.getMaxLocalRawBrightness(pos.above()) >= MAX_SPREAD_LIGHT) {
            return;
        }

        BlockState grass = this.defaultBlockState();
        for (int i = 0; i < SPREAD_ATTEMPTS; i++) {
            // Random target within x/z +-1 and y from -3 to +1, like vanilla.
            BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
            if (level.getBlockState(target).is(PhaseBlocks.PULSING_DIRT) && canSpreadTo(grass, level, target)) {
                level.setBlockAndUpdate(target, grass);
            }
        }
    }
}
