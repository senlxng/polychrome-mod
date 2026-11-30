package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.utilities.SlotLock;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Slot Locker: the drop key (Q, Ctrl+Q) with no screen open calls {@code LocalPlayer.drop} while the
 * game handles its keys, before any tick listener runs, so this is the one place to stop it. The
 * item stays in the slot and nothing is sent to the server. One boolean check when nothing is locked.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void polychrome$slotLockDrop(boolean all, CallbackInfoReturnable<Boolean> cir) {
		if (SlotLock.enabled && SlotLock.blocksDrop((LocalPlayer) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
