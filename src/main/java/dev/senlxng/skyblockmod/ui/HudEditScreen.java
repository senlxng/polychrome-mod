package dev.senlxng.skyblockmod.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.HudElement;
import dev.senlxng.skyblockmod.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * HUD edit mode: drag elements to move them, scroll to resize, right-click to reset.
 * Elements snap to the screen edges, the centre lines and each other (hold Shift to place
 * freely). Arrow keys nudge the selected element by 1 pixel (Shift: 10).
 */
public final class HudEditScreen extends Screen {
	private static final int SNAP = 4;
	private static final int EDGE = 2;
	private static final int NONE = Integer.MIN_VALUE;
	private static final String HINT_1 = "Drag to move  ·  Scroll to resize  ·  Right-click to reset";
	private static final String HINT_2 = "Hold Shift to place freely  ·  Arrow keys nudge  ·  Esc when done";

	private final Screen parent;
	private HudElement[] elements = new HudElement[0];
	private HudElement dragging;
	private HudElement selected;
	private double grabX;
	private double grabY;
	private int guideX = NONE;
	private int guideY = NONE;

	// Result of the last snapAxis() call (fields, so snapping allocates nothing)
	private int snapDelta;
	private int snapGuide;

	public HudEditScreen(Screen parent) {
		super(Component.literal("Edit HUD"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		elements = ModuleManager.activeHudElements();
		int y = height / 2 + 24;
		addRenderableWidget(Button.builder(Component.literal("Reset all"), b -> resetAll())
				.bounds(width / 2 - 102, y, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
				.bounds(width / 2 + 2, y, 100, 20).build());
	}

	@Override
	public void added() {
		super.added();
		ModuleManager.setHudSuppressed(true);
	}

	@Override
	public void removed() {
		ModuleManager.setHudSuppressed(false);
		ConfigManager.markDirty();
		super.removed();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private void resetAll() {
		for (HudElement e : elements) {
			e.reset();
		}
		ConfigManager.markDirty();
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		if (minecraft.level == null) {
			super.extractBackground(g, mouseX, mouseY, partialTick); // title screen: normal background
		}
		// No blur in game, so you can see what the HUD sits on
		g.fill(0, 0, width, height, 0x50000000);
		g.verticalLine(width / 2, 0, height, 0x18FFFFFF);
		g.horizontalLine(0, width, height / 2, 0x18FFFFFF);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick); // background + buttons

		// Hints sit under the buttons, in the middle where HUD elements rarely go
		int hy = height / 2 + 50;
		g.centeredText(font, HINT_1, width / 2, hy, Theme.TEXT);
		g.centeredText(font, HINT_2, width / 2, hy + 11, Theme.TEXT_DIM);

		if (elements.length == 0) {
			g.centeredText(font, "Nothing to place yet.", width / 2, height / 2 - 20, Theme.TEXT);
			g.centeredText(font, "Turn on a module that shows something on screen, like Debug Overlay.",
					width / 2, height / 2 - 8, Theme.TEXT_DIM);
			return;
		}

		HudElement hovered = dragging != null ? dragging : elementAt(mouseX, mouseY);
		for (HudElement e : elements) {
			boolean preview = !e.hasContent();
			e.renderPlaced(g, font, preview);
			int x = e.screenX(width, preview);
			int y = e.screenY(height, preview);
			int w = e.scaledWidth(preview);
			int h = e.scaledHeight(preview);
			int border = e == selected ? Theme.ACCENT : e == hovered ? Theme.BORDER_FOCUS : 0x80FFFFFF;
			g.outline(x - 1, y - 1, w + 2, h + 2, border);
		}

		if (guideX != NONE) {
			g.verticalLine(guideX, 0, height, Theme.ACCENT);
		}
		if (guideY != NONE) {
			g.horizontalLine(0, width, guideY, Theme.ACCENT);
		}

		HudElement labelled = hovered != null ? hovered : selected;
		if (labelled != null) {
			drawLabel(g, labelled);
		}
	}

	private void drawLabel(GuiGraphicsExtractor g, HudElement e) {
		boolean preview = !e.hasContent();
		String label = e.name + "  " + Math.round(e.scale() * 100) + "%";
		int x = e.screenX(width, preview);
		int y = e.screenY(height, preview);
		int lw = font.width(label) + 6;
		int ly = y - 13 >= 0 ? y - 13 : y + e.scaledHeight(preview) + 3;
		int lx = Math.min(Math.max(0, x), width - lw);
		g.fill(lx, ly, lx + lw, ly + 11, 0xC0000000);
		g.text(font, label, lx + 3, ly + 2, Theme.TEXT, false);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		HudElement hit = elementAt(event.x(), event.y());
		if (hit != null) {
			if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
				boolean preview = !hit.hasContent();
				dragging = hit;
				selected = hit;
				grabX = event.x() - hit.screenX(width, preview);
				grabY = event.y() - hit.screenY(height, preview);
				return true;
			}
			if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
				hit.reset();
				selected = hit;
				ConfigManager.markDirty();
				return true;
			}
		}
		if (super.mouseClicked(event, doubleClick)) {
			return true; // a button
		}
		selected = null;
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null && event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			move(dragging, event.x() - grabX, event.y() - grabY, !event.hasShiftDown());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			guideX = NONE;
			guideY = NONE;
			ConfigManager.markDirty();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		HudElement e = elementAt(mouseX, mouseY);
		if (e == null) {
			e = selected;
		}
		if (e == null || scrollY == 0) {
			return false;
		}
		// Resize around the element's centre so it doesn't jump
		boolean preview = !e.hasContent();
		int cx = e.screenX(width, preview) + e.scaledWidth(preview) / 2;
		int cy = e.screenY(height, preview) + e.scaledHeight(preview) / 2;
		e.setScale(e.scale() + (scrollY > 0 ? 0.1f : -0.1f));
		e.setScreenPos(cx - e.scaledWidth(preview) / 2, cy - e.scaledHeight(preview) / 2, width, height, preview);
		selected = e;
		ConfigManager.markDirty();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (selected != null) {
			int step = event.hasShiftDown() ? 10 : 1;
			int dx = 0;
			int dy = 0;
			switch (event.key()) {
				case InputConstants.KEY_LEFT -> dx = -step;
				case InputConstants.KEY_RIGHT -> dx = step;
				case InputConstants.KEY_UP -> dy = -step;
				case InputConstants.KEY_DOWN -> dy = step;
				default -> {
				}
			}
			if (dx != 0 || dy != 0) {
				boolean preview = !selected.hasContent();
				selected.setScreenPos(selected.screenX(width, preview) + dx, selected.screenY(height, preview) + dy,
						width, height, preview);
				ConfigManager.markDirty();
				return true;
			}
		}
		return super.keyPressed(event);
	}

	// ------------------------------------------------------------------ helpers

	/** Topmost element under the mouse (the last one drawn wins). */
	private HudElement elementAt(double mx, double my) {
		for (int i = elements.length - 1; i >= 0; i--) {
			HudElement e = elements[i];
			boolean preview = !e.hasContent();
			int x = e.screenX(width, preview);
			int y = e.screenY(height, preview);
			if (mx >= x && mx < x + e.scaledWidth(preview) && my >= y && my < y + e.scaledHeight(preview)) {
				return e;
			}
		}
		return null;
	}

	private void move(HudElement e, double rawX, double rawY, boolean snap) {
		boolean preview = !e.hasContent();
		int w = e.scaledWidth(preview);
		int h = e.scaledHeight(preview);
		int x = (int) Math.round(rawX);
		int y = (int) Math.round(rawY);
		guideX = NONE;
		guideY = NONE;
		if (snap) {
			snapAxis(e, x, w, width, true);
			if (snapGuide != NONE) {
				x += snapDelta;
				guideX = snapGuide;
			}
			snapAxis(e, y, h, height, false);
			if (snapGuide != NONE) {
				y += snapDelta;
				guideY = snapGuide;
			}
		}
		x = Math.max(0, Math.min(width - w, x));
		y = Math.max(0, Math.min(height - h, y));
		e.setScreenPos(x, y, width, height, preview);
	}

	/**
	 * Finds the closest line (screen edge, screen centre, or another element's edge/centre)
	 * to the element's start, middle or end on one axis. Sets snapDelta/snapGuide.
	 */
	private void snapAxis(HudElement self, int pos, int size, int screen, boolean xAxis) {
		snapDelta = SNAP + 1;
		snapGuide = NONE;
		trySnap(pos, size, EDGE);
		trySnap(pos, size, screen - EDGE);
		trySnap(pos, size, screen / 2);
		for (HudElement o : elements) {
			if (o == self) {
				continue;
			}
			boolean preview = !o.hasContent();
			int start = xAxis ? o.screenX(width, preview) : o.screenY(height, preview);
			int len = xAxis ? o.scaledWidth(preview) : o.scaledHeight(preview);
			trySnap(pos, size, start);
			trySnap(pos, size, start + len);
			trySnap(pos, size, start + len / 2);
		}
		if (Math.abs(snapDelta) > SNAP) {
			snapGuide = NONE;
		}
	}

	private void trySnap(int pos, int size, int line) {
		check(line - pos, line);              // start edge
		check(line - (pos + size), line);     // end edge
		check(line - (pos + size / 2), line); // middle
	}

	private void check(int delta, int line) {
		if (Math.abs(delta) < Math.abs(snapDelta)) {
			snapDelta = delta;
			snapGuide = line;
		}
	}
}
