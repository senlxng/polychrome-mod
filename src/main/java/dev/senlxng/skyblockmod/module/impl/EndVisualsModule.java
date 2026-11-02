package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.visuals.ColorMath;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Spec 4.5: in The End, a darker world and brighter, pink-tinted mobs.
 *
 * <p>Only active when {@code SkyblockContext} says you're on The End island (or, if turned
 * on, in any End dimension). With an Iris shader pack on, the pink mobs keep working but the
 * world isn't darkened (the pack lights the world itself), and it says so once.
 */
public final class EndVisualsModule extends Module implements TickListener {
	private static final int DEFAULT_PINK = 0xFFFF6EC7;

	private final NumberSetting brightness = add(new NumberSetting(
			"brightness", "World brightness", "How bright the End stays (100% = normal)", 55, 10, 100, 5, "%"));
	private final BooleanSetting tintMobs = add(new BooleanSetting(
			"tint_mobs", "Pink mobs", "Make mobs brighter with a coloured glow", true));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Mob colour", "Colour of the glow", DEFAULT_PINK));
	private final NumberSetting strength = add(new NumberSetting(
			"strength", "Glow strength", "How strongly mobs glow in that colour", 35, 0, 100, 5, "%"));
	private final NumberSetting mobLight = add(new NumberSetting(
			"mob_light", "Mob brightness", "How brightly lit mobs are, whatever the world light", 100, 0, 100, 10, "%"));
	private final ChoiceSetting which = add(new ChoiceSetting(
			"which", "Which mobs", "Only hostile mobs, or every mob", 0, "Hostile mobs", "All mobs"));
	private final ChoiceSetting shaders = add(new ChoiceSetting(
			"shaders", "With shader packs", "Shader packs light the world themselves; darkening does little there", 0,
			"Don't darken", "Darken anyway"));
	private final BooleanSetting anyEnd = add(new BooleanSetting(
			"any_end", "Any End world", "Also work in a normal End dimension (single player)", false));

	private boolean noticeShown;

	public EndVisualsModule() {
		super("end_visuals", "End Visuals",
				"Darker End with brighter, pink-tinted mobs (only in The End)", Category.VISUALS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		EndVisuals.active = false;
		EndVisuals.worldFactor = 1f;
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean inEnd = SkyblockContext.island() == Island.THE_END
				|| (anyEnd.get() && mc.level != null && mc.level.dimension() == Level.END);
		// Tested with Iris + Complementary: the mob glow works, the lightmap darkening has no
		// visible effect (the pack lights the world itself). So with a pack on, only the
		// darkening is skipped, and we say so once.
		boolean skipDarkening = false;
		if (inEnd && shaders.index() == 0 && EndVisuals.shadersOn()) {
			skipDarkening = true;
			if (!noticeShown && mc.player != null) {
				noticeShown = true;
				mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
						.append(Component.literal("A shader pack is on, so End Visuals won't darken the world (shaders do their "
								+ "own lighting). Pink mobs still work.").withStyle(ChatFormatting.GRAY)));
			}
		}

		// Ease the darkness in and out over about half a second instead of jumping
		float target = inEnd && !skipDarkening ? (float) (brightness.get() / 100.0) : 1f;
		float f = EndVisuals.worldFactor;
		f += (target - f) * 0.2f;
		if (Math.abs(target - f) < 0.005f) {
			f = target;
		}
		EndVisuals.worldFactor = f;
		EndVisuals.active = inEnd || f < 0.999f; // stay active until fully faded out

		EndVisuals.tintMobs = inEnd && tintMobs.get();
		EndVisuals.allMobs = which.index() == 1;
		EndVisuals.glowColor = strength.get() <= 0 ? 0 : ColorMath.scale(color.get(), (float) (strength.get() / 100.0));
		EndVisuals.mobLight = (int) Math.round(mobLight.get() / 100.0 * 15);
		lastTinted = EndVisuals.tintedCount;
		EndVisuals.tintedCount = 0;
	}

	private int lastTinted;

	/** Mobs tinted during the last tick (smoke test / debug). */
	public int lastTinted() {
		return lastTinted;
	}

	/** True once the "shader pack: no darkening" chat notice was shown (smoke test). */
	public boolean noticeShown() {
		return noticeShown;
	}

	/** 0 = pause with shader packs, 1 = try anyway (smoke test). */
	public void setShaderMode(int index) {
		shaders.setIndex(index);
	}

	/** Lets the smoke test use a normal End world. */
	public void setAnyEnd(boolean value) {
		anyEnd.set(value);
	}
}
