package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.ui.Anim;
import dev.senlxng.skyblockmod.utilities.ReduceMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;

/**
 * Reduce Motion: a calmer screen for long sessions. Your arm swings in slow motion (only how
 * it looks), and Minecraft's own motion settings are turned down: view bobbing, the hurt
 * shake, nausea/portal wobble, speed FOV zoom, darkness pulsing, lightning flashes and the
 * enchant shimmer. Polychrome's menus stop sliding and fading. Your own settings are
 * remembered and put back when you turn this off.
 */
public final class ReduceMotionModule extends Module implements TickListener {
	private final BooleanSetting swing = add(new BooleanSetting(
			"swing", "Slow arm swing", "Your arm swings in slow motion (only the look; attacks aren't slowed)", true));
	private final NumberSetting swingSpeed = add(new NumberSetting(
			"swing_speed", "Swing speed", "How fast the swing plays (1 = normal)", 0.5, 0.25, 1, 0.05, "x"));
	private final BooleanSetting everyone = add(new BooleanSetting(
			"everyone", "Others too", "Also slow other players' and mobs' swings", false));
	private final BooleanSetting bobbing = add(new BooleanSetting(
			"bobbing", "No view bobbing", "The camera doesn't bounce while you walk", true));
	private final BooleanSetting shake = add(new BooleanSetting(
			"shake", "No hurt shake", "The screen doesn't tilt when you take damage", true));
	private final BooleanSetting effects = add(new BooleanSetting(
			"effects", "Calm screen effects", "No nausea/portal wobble, speed FOV zoom or darkness pulsing", true));
	private final BooleanSetting flashes = add(new BooleanSetting(
			"flashes", "No lightning flashes", "Lightning doesn't flash the sky", true));
	private final BooleanSetting glint = add(new BooleanSetting(
			"glint", "Slow enchant shimmer", "The glint on enchanted items moves slowly", true));
	private final BooleanSetting menus = add(new BooleanSetting(
			"menus", "Calm menus", "Polychrome's menus and boxes appear instantly instead of sliding", true));

	/** Your own value of each option we changed, by option name (saved, so a restart still restores them). */
	private final JsonObject originals = new JsonObject();
	private int ticks;

	public ReduceMotionModule() {
		super("reduce_motion", "Reduce Motion", "Calmer screen: slow-motion arm swing, less shaking, bobbing and flashing",
				Category.VISUALS);
	}

	@Override
	protected void onEnable() {
		ticks = 19; // apply on the next tick
	}

	@Override
	protected void onDisable() {
		ReduceMotion.slowSwing = false;
		Anim.reduced = false;
		restoreAll(Minecraft.getInstance().options);
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("originals", originals.deepCopy());
	}

	@Override
	public void loadData(JsonObject in) {
		for (String k : originals.keySet().toArray(new String[0])) {
			originals.remove(k);
		}
		JsonElement el = in.get("originals");
		if (el != null && el.isJsonObject()) {
			for (var e : el.getAsJsonObject().entrySet()) {
				originals.add(e.getKey(), e.getValue());
			}
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		ReduceMotion.slowSwing = swing.get();
		ReduceMotion.swingSpeed = (float) swingSpeed.get();
		ReduceMotion.everyone = everyone.get();
		Anim.reduced = menus.get();
		if (++ticks % 20 == 0) {
			apply(mc.options);
		}
	}

	/** Sets the calm value of every option whose setting is on, puts back the others (also the smoke test's way in). */
	public void apply(Options o) {
		boolean changed = false;
		changed |= bool("bobView", o.bobView(), bobbing.get(), false);
		changed |= dbl("damageTilt", o.damageTiltStrength(), shake.get(), 0.0);
		changed |= dbl("screenEffect", o.screenEffectScale(), effects.get(), 0.0);
		changed |= dbl("fovEffect", o.fovEffectScale(), effects.get(), 0.0);
		changed |= dbl("darkness", o.darknessEffectScale(), effects.get(), 0.0);
		changed |= bool("lightning", o.hideLightningFlash(), flashes.get(), true);
		changed |= dbl("glintSpeed", o.glintSpeed(), glint.get(), 0.1);
		if (changed) {
			o.save();
			ConfigManager.markDirty();
		}
	}

	private boolean bool(String key, OptionInstance<Boolean> opt, boolean calm, boolean calmValue) {
		if (calm) {
			if (!originals.has(key)) {
				originals.addProperty(key, opt.get());
			}
			if (opt.get() != calmValue) {
				opt.set(calmValue);
				return true;
			}
			return false;
		}
		if (originals.has(key)) {
			opt.set(originals.get(key).getAsBoolean());
			originals.remove(key);
			return true;
		}
		return false;
	}

	private boolean dbl(String key, OptionInstance<Double> opt, boolean calm, double calmValue) {
		if (calm) {
			if (!originals.has(key)) {
				originals.addProperty(key, opt.get());
			}
			if (Math.abs(opt.get() - calmValue) > 1e-9) {
				opt.set(calmValue);
				return true;
			}
			return false;
		}
		if (originals.has(key)) {
			opt.set(originals.get(key).getAsDouble());
			originals.remove(key);
			return true;
		}
		return false;
	}

	/** Puts every changed option back to your own value. */
	private void restoreAll(Options o) {
		if (originals.size() == 0) {
			return;
		}
		if (originals.has("bobView")) {
			o.bobView().set(originals.get("bobView").getAsBoolean());
		}
		if (originals.has("lightning")) {
			o.hideLightningFlash().set(originals.get("lightning").getAsBoolean());
		}
		restore(o.damageTiltStrength(), "damageTilt");
		restore(o.screenEffectScale(), "screenEffect");
		restore(o.fovEffectScale(), "fovEffect");
		restore(o.darknessEffectScale(), "darkness");
		restore(o.glintSpeed(), "glintSpeed");
		for (String k : originals.keySet().toArray(new String[0])) {
			originals.remove(k);
		}
		o.save();
		ConfigManager.markDirty();
	}

	private void restore(OptionInstance<Double> opt, String key) {
		if (originals.has(key)) {
			opt.set(originals.get(key).getAsDouble());
		}
	}
}
