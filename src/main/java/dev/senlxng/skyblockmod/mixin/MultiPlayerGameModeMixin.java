package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.utilities.SlotLock;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Slot Locker: every click in an inventory or chest (drop, move, shift-click, number-key swap,
 * dragging out of the window) goes through here, so this is the one place where a click on a
 * locked slot can be stopped. Fabric has no event for it. One boolean check when nothing is locked.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
	private void polychrome$slotLock(int containerId, int slotId, int button, ContainerInput input, Player player,
			CallbackInfo ci) {
		if (SlotLock.enabled && SlotLock.blocksInput(containerId, slotId, button, input, player)) {
			ci.cancel();
		}
	}

	/** Drop key (Q, Ctrl+Q) with no screen open: since 26.3 it goes through here instead of LocalPlayer.drop. */
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void polychrome$slotLockDrop(LocalPlayer player, boolean all, CallbackInfo ci) {
		if (SlotLock.enabled && SlotLock.blocksDrop(player)) {
			ci.cancel();
		}
	}
}
