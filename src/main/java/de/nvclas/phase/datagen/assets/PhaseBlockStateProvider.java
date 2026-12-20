package de.nvclas.phase.datagen.assets;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.PhaseBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.ArrayList;
import java.util.List;

public class PhaseBlockStateProvider extends BlockStateProvider {
    private static final String BLOCK_PATH = "block/";
    private static final int[] NO_ROTATION = {0};
    private static final int[] HALF_ROTATION = {0, 180};
    private static final int[] FULL_ROTATION = {0, 90, 180, 270};

    public PhaseBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, Phase.MODID, exFileHelper);
    }

    private static ConfiguredModel[] configuredModels(List<ModelFile> models, BlockModelOptions options) {
        List<ConfiguredModel> variants = new ArrayList<>();
        for (ModelFile model : models) {
            for (int x : options.xRotations) {
                for (int y : options.yRotations) {
                    variants.add(ConfiguredModel.builder()
                            .modelFile(model)
                            .rotationX(x)
                            .rotationY(y)
                            .buildLast());
                }
            }
        }
        return variants.toArray(ConfiguredModel[]::new);
    }

    @Override
    protected void registerStatesAndModels() {
        // Randomized rotation/mirroring is a cheap way to hide the tiling of a texture.
        cubeAllBlock(PhaseBlocks.FRACTURED_STONE.get(),
                BlockModelOptions.create().mirror().rotations(NO_ROTATION, HALF_ROTATION));
        cubeAllBlock(PhaseBlocks.FRACTURED_COBBLESTONE.get());
        cubeBottomTopBlock(PhaseBlocks.PULSING_GRASS.get(), sideTexture(PhaseBlocks.PULSING_GRASS.get()),
                blockTexture(PhaseBlocks.PULSING_DIRT.get()), topTexture(PhaseBlocks.PULSING_GRASS.get()),
                BlockModelOptions.create().rotations(NO_ROTATION, FULL_ROTATION));
        cubeAllBlock(PhaseBlocks.PULSING_DIRT.get(),
                BlockModelOptions.create().rotations(NO_ROTATION, FULL_ROTATION));
        fluidBlock(PhaseBlocks.LIQUID_TIME.get());
    }

    private void cubeAllBlock(Block block) {
        simpleBlockWithItem(block, cubeAll(block));
    }

    private void cubeAllBlock(Block block, BlockModelOptions options) {
        ModelFile normalModel = cubeAll(block);
        List<ModelFile> models = options.mirrored ? List.of(normalModel, cubeMirroredAll(block))
                : List.of(normalModel);
        blockWithItem(block, models, options);
    }

    private void cubeBottomTopBlock(Block block, ResourceLocation sideTexture, ResourceLocation bottomTexture,
            ResourceLocation topTexture, BlockModelOptions options) {
        ModelFile normalModel = models().cubeBottomTop(blockName(block), sideTexture, bottomTexture, topTexture);
        List<ModelFile> models = options.mirrored
                ? List.of(normalModel, cubeMirroredBottomTop(block, sideTexture, bottomTexture, topTexture))
                : List.of(normalModel);
        blockWithItem(block, models, options);
    }

    /**
     * Writes the blockstate with one random variant per model/rotation combination. The first model is also used
     * as the item model.
     */
    private void blockWithItem(Block block, List<ModelFile> models, BlockModelOptions options) {
        ConfiguredModel[] variants = configuredModels(models, options);
        getVariantBuilder(block).partialState().setModels(variants);
        simpleBlockItem(block, models.getFirst());
    }

    private void fluidBlock(Block block) {
        // The fluid is rendered by the fluid renderer; the block model only provides the particle texture.
        ModelFile model = models().getExistingFile(mcLoc("block/water"));
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .build());
    }

    private ModelFile cubeMirroredAll(Block block) {
        return models().withExistingParent(blockName(block) + "_mirrored", mcLoc("block/cube_mirrored_all"))
                .texture("all", blockTexture(block));
    }

    private ModelFile cubeMirroredBottomTop(Block block, ResourceLocation sideTexture,
            ResourceLocation bottomTexture, ResourceLocation topTexture) {
        return models().withExistingParent(blockName(block) + "_mirrored", mcLoc("block/cube_mirrored"))
                .texture("side", sideTexture)
                .texture("bottom", bottomTexture)
                .texture("top", topTexture);
    }

    private ResourceLocation sideTexture(Block block) {
        return modLoc(BLOCK_PATH + blockName(block) + "_side");
    }

    private ResourceLocation topTexture(Block block) {
        return modLoc(BLOCK_PATH + blockName(block) + "_top");
    }

    private String blockName(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    /**
     * Which extra variants to generate for a block: mirrored model and x/y rotations.
     */
    private static final class BlockModelOptions {
        private int[] xRotations = NO_ROTATION;
        private int[] yRotations = NO_ROTATION;
        private boolean mirrored = false;

        private static BlockModelOptions create() {
            return new BlockModelOptions();
        }

        private BlockModelOptions rotations(int[] xRotations, int[] yRotations) {
            this.xRotations = xRotations;
            this.yRotations = yRotations;
            return this;
        }

        private BlockModelOptions mirror() {
            this.mirrored = true;
            return this;
        }
    }
}
