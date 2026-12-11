package de.nvclas.phase.content.fluids;

import de.nvclas.phase.Phase;
import de.nvclas.phase.registries.fluids.PhaseFluidTypes;
import lombok.experimental.UtilityClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Gameplay effects of Liquid Time. The handlers are registered automatically through {@link EventBusSubscriber}.
 */
@EventBusSubscriber(modid = Phase.MODID)
@UtilityClass
public class LiquidTimeEvents {
    private static final float MINING_SPEED_MULTIPLIER = 2.0f;
    private static final double MOVEMENT_SPEED_MULTIPLIER = 2.0;
    private static final double SWIM_SPEED_MULTIPLIER = 2.0;

    private static final ResourceLocation MOVEMENT_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(Phase.MODID, "liquid_time_movement_speed");
    private static final ResourceLocation SWIM_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(Phase.MODID, "liquid_time_swim_speed");

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity().isEyeInFluidType(PhaseFluidTypes.LIQUID_TIME.get())) {
            event.setNewSpeed(event.getOriginalSpeed() * MINING_SPEED_MULTIPLIER);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }

        boolean inLiquidTime = living.isEyeInFluidType(PhaseFluidTypes.LIQUID_TIME.get());
        applySpeedModifier(living.getAttribute(Attributes.MOVEMENT_SPEED), MOVEMENT_SPEED_ID,
                MOVEMENT_SPEED_MULTIPLIER, inLiquidTime);
        applySpeedModifier(living.getAttribute(NeoForgeMod.SWIM_SPEED), SWIM_SPEED_ID, SWIM_SPEED_MULTIPLIER,
                inLiquidTime);
    }

    /**
     * Adds or removes a transient modifier. Removing first makes this idempotent: it runs every tick, and adding a
     * modifier whose id already exists would throw.
     */
    private static void applySpeedModifier(AttributeInstance attribute, ResourceLocation id, double multiplier,
            boolean shouldApply) {
        if (attribute == null) {
            return;
        }

        attribute.removeModifier(id);

        if (shouldApply) {
            // ADD_MULTIPLIED_BASE adds (base * value), so a factor of 2.0 needs a value of 1.0.
            attribute.addTransientModifier(
                    new AttributeModifier(id, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @SubscribeEvent
    public static void onCropGrow(CropGrowEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        BlockPos cropPos = event.getPos();
        BlockState cropState = event.getState();

        if (!(cropState.getBlock() instanceof CropBlock cropBlock) || cropBlock.isMaxAge(cropState)) {
            return;
        }

        // Look at the farmland below the crop: Liquid Time next to it gives a bonus growth step.
        if (isNextToLiquidTime(level, cropPos.below())) {
            level.setBlock(cropPos, cropBlock.getStateForAge(cropBlock.getAge(cropState) + 1), 2);
        }
    }

    private static boolean isNextToLiquidTime(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).getFluidType() == PhaseFluidTypes.LIQUID_TIME.get()) {
                return true;
            }
        }
        return false;
    }
}
