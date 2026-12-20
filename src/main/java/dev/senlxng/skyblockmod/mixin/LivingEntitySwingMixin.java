package dev.senlxng.skyblockmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.senlxng.skyblockmod.utilities.ReduceMotion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Reduce Motion: makes the arm swing animation last longer on your screen. Only the look
 * changes (the client's own animation timer); attacks and clicks are sent as usual. Fabric
 * has no event for this.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySwingMixin {
	@ModifyReturnValue(method = "getModifiedSwingDuration", at = @At("RETURN"))
	private int polychrome$slowSwing(int ticks) {
		if (!ReduceMotion.slowSwing) {
			return ticks;
		}
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level().isClientSide() || (!ReduceMotion.everyone && !(self instanceof LocalPlayer))) {
			return ticks;
		}
		return ReduceMotion.duration(ticks);
	}
}
