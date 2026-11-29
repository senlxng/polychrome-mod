package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.forge.ForgeHelperView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The Forge Helper on its own screen (/polychrome forge): the same panels, filling the window. */
public final class ForgeScreen extends net.minecraft.client.gui.screens.Screen {
	private final ForgeHelperView view;

	public ForgeScreen(ForgeHelperView view) {
		super(Component.literal("Forge Helper"));
		this.view = view;
	}

	@Override
	protected void init() {
		view.layout(font, width, height, width / 2, 28, 0, height - 34);
		addRenderableWidget(view.amount);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		super.extractRenderState(g, mx, my, pt);
		view.render(g, font, mx, my);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (view.overAmount(e.x(), e.y())) {
			return super.mouseClicked(e, doubleClick);
		}
		if (view.amount.isFocused()) {
			view.amount.setFocused(false);
			setFocused(null);
		}
		return view.click(e.x(), e.y(), e.button()) || super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return view.drag(e.x(), e.y()) || super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		return view.release() || super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return view.scroll(mx, my, sy != 0 ? sy : sx) || super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
