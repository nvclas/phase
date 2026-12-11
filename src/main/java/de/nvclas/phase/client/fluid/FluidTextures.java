package de.nvclas.phase.client.fluid;

import net.minecraft.resources.ResourceLocation;

/**
 * Block-atlas textures used to render a fluid.
 *
 * @param still   the surface of a source block
 * @param flowing the sides of flowing fluid
 * @param overlay the side shown where the fluid touches another fluid or a glass-like block
 */
public record FluidTextures(ResourceLocation still, ResourceLocation flowing, ResourceLocation overlay) {
}
