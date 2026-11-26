package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.events.DianaState;
import dev.senlxng.skyblockmod.mining.ChestParticles;
import dev.senlxng.skyblockmod.utilities.HideSnow;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Diana: sees particle packets for a few seconds after the Ancestral Spade is used. Powder
 * Mining: particles next to treasure chests while on a mining island. Hide Snow: snow-type
 * particles are dropped at HEAD (before the game thread hop; only the packet is read). Fabric has
 * no particle event. At TAIL the packet is already on the game thread; one boolean check
 * otherwise.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Inject(method = "handleParticleEvent", at = @At("HEAD"), cancellable = true)
	private void polychrome$hideSnow(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
		if (HideSnow.particles) {
			ParticleType<?> t = packet.getParticle().getType();
			if (t == ParticleTypes.SNOWFLAKE || t == ParticleTypes.ITEM_SNOWBALL || t == ParticleTypes.WHITE_ASH) {
				HideSnow.dropped++;
				ci.cancel();
			}
		}
	}

	@Inject(method = "handleParticleEvent", at = @At("TAIL"))
	private void polychrome$particle(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
		if (DianaState.listening) {
			DianaState.particle(packet);
		}
		if (ChestParticles.listening) {
			ChestParticles.particle(packet);
		}
	}
}
