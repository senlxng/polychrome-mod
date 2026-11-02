package dev.senlxng.skyblockmod.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.senlxng.skyblockmod.highlight.MobGlow;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Draws a marked mob's model once more with an additive, glowing colour, the way Minecraft
 * draws glowing spider and enderman eyes. That makes even black mobs (endermen) glow.
 * Two users: Mob Highlights ({@link MobGlow}, e.g. cyan Ice Walkers) and End Visuals (pink).
 * A highlight colour wins over the End tint. Same depth test as the mob itself and no
 * outline, so nothing shows through walls. Added to every living-entity renderer through
 * Fabric's layer callback (no mixin).
 */
public final class GlowLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	private static final Identifier WHITE = Identifier.fromNamespaceAndPath("polychrome", "textures/entity/white.png");
	private static RenderType type;

	public GlowLayer(RenderLayerParent<S, M> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		int color = 0;
		if (MobGlow.active) {
			color = state.getDataOrDefault(MobGlow.COLOR, MobGlow.NONE);
			if (color != 0) {
				MobGlow.drawnCount++;
			}
		}
		if (color == 0 && EndVisuals.active && EndVisuals.glowColor != 0
				&& state.getDataOrDefault(EndVisuals.TINTED, Boolean.FALSE) == Boolean.TRUE) {
			color = EndVisuals.glowColor;
		}
		if (color == 0) {
			return; // the common case: one or two checks and out
		}
		if (type == null) {
			type = RenderTypes.eyes(WHITE);
		}
		collector.order(1).submitModel(getParentModel(), state, poseStack, type, light, OverlayTexture.NO_OVERLAY,
				color, null, EntityRenderState.NO_OUTLINE, null);
	}
}
