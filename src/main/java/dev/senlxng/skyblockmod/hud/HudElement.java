package dev.senlxng.skyblockmod.hud;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.module.Module;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Something a module draws on the HUD that the player can move and resize in edit mode.
 *
 * <p>Position is stored as a fraction (0..1) of the free space on each axis, so an element
 * at the right edge stays at the right edge when the window size changes.
 *
 * <p>Subclasses only say how big they are and how to draw themselves at (0, 0); moving
 * and scaling is done for them. Keep {@link #render} allocation-free: build text in a tick
 * and just draw it here.
 */
public abstract class HudElement {
	public static final float MIN_SCALE = 0.5f;
	public static final float MAX_SCALE = 3.0f;

	public final String id;
	public final String name;
	private final float defaultX;
	private final float defaultY;

	private float x;
	private float y;
	private float scale = 1f;
	private Module owner;

	/**
	 * @param defaultX 0 = left edge, 1 = right edge
	 * @param defaultY 0 = top edge, 1 = bottom edge
	 */
	protected HudElement(String id, String name, float defaultX, float defaultY) {
		this.id = id;
		this.name = name;
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		this.x = defaultX;
		this.y = defaultY;
	}

	/** Unscaled width in GUI pixels. {@code preview} is true in edit mode when there's no live data. */
	public abstract int width(boolean preview);

	public abstract int height(boolean preview);

	/** Draws at (0, 0), unscaled. In edit mode with no live data, {@code preview} is true: draw sample content. */
	public abstract void render(GuiGraphicsExtractor g, Font font, boolean preview);

	/** False hides it in game (e.g. nothing to show right now). Edit mode always shows it. */
	public boolean hasContent() {
		return true;
	}

	// ---- Placement ----

	public final Module owner() {
		return owner;
	}

	/** Called by {@link Module#addHud}. */
	public final void setOwner(Module m) {
		if (owner != null) {
			throw new IllegalStateException("HUD element " + id + " already belongs to " + owner.id);
		}
		owner = m;
	}

	public final float scale() {
		return scale;
	}

	public final void setScale(float s) {
		scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round(s * 20) / 20f)); // 5% steps
	}

	public final int scaledWidth(boolean preview) {
		return Math.round(width(preview) * scale);
	}

	public final int scaledHeight(boolean preview) {
		return Math.round(height(preview) * scale);
	}

	public final int screenX(int guiWidth, boolean preview) {
		return Math.round(x * Math.max(0, guiWidth - scaledWidth(preview)));
	}

	public final int screenY(int guiHeight, boolean preview) {
		return Math.round(y * Math.max(0, guiHeight - scaledHeight(preview)));
	}

	/** Moves the element so its top-left corner is at (px, py), kept on screen. */
	public final void setScreenPos(int px, int py, int guiWidth, int guiHeight, boolean preview) {
		int freeX = Math.max(0, guiWidth - scaledWidth(preview));
		int freeY = Math.max(0, guiHeight - scaledHeight(preview));
		x = freeX == 0 ? 0 : clamp01((float) px / freeX);
		y = freeY == 0 ? 0 : clamp01((float) py / freeY);
	}

	public final void reset() {
		x = defaultX;
		y = defaultY;
		scale = 1f;
	}

	/** Draws the element at its place with its scale. Used by the HUD and by edit mode. */
	public final void renderPlaced(GuiGraphicsExtractor g, Font font, boolean preview) {
		int px = screenX(g.guiWidth(), preview);
		int py = screenY(g.guiHeight(), preview);
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(px, py);
		if (scale != 1f) {
			pose.scale(scale, scale);
		}
		render(g, font, preview);
		pose.popMatrix();
	}

	// ---- Config ----

	public final JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("x", x);
		o.addProperty("y", y);
		o.addProperty("scale", scale);
		return o;
	}

	public final void fromJson(JsonElement el) {
		if (el == null || !el.isJsonObject()) {
			reset();
			return;
		}
		JsonObject o = el.getAsJsonObject();
		x = o.has("x") ? clamp01(o.get("x").getAsFloat()) : defaultX;
		y = o.has("y") ? clamp01(o.get("y").getAsFloat()) : defaultY;
		setScale(o.has("scale") ? o.get("scale").getAsFloat() : 1f);
	}

	private static float clamp01(float f) {
		return Float.isNaN(f) ? 0 : Math.max(0, Math.min(1, f));
	}
}
