package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.module.impl.ProfileViewerModule;
import dev.senlxng.skyblockmod.profile.PlayerActions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Player Interactions (0.5.23-alpha): opened from the button on Hypixel's right-click menu.
 * One button per {@link PlayerActions.Action}; each click sends at most one command.
 */
public final class PlayerInteractionsScreen extends Screen {
	private static final int PAD = 6;
	private static final int HEADER = 24;
	private static final int ROW = 20;

	private final ProfileViewerModule module;
	private final String name;
	private final Map<String, Runnable> actions = new HashMap<>();
	private int px;
	private int py;
	private int pw;
	private int ph;
	private String note = "";
	private long noteAt;

	public PlayerInteractionsScreen(ProfileViewerModule module, String name, Screen from) {
		super(Component.literal("Player Interactions"));
		this.module = module;
		this.name = name;
	}

	@Override
	protected void init() {
		actions.clear();
		PlayerActions.Action[] all = PlayerActions.Action.values();
		pw = 170;
		ph = HEADER + all.length * ROW + PAD;
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		int y = py + HEADER;
		for (PlayerActions.Action a : all) {
			Runnable run = () -> {
				String said = module.run(a, name);
				if (!said.isEmpty()) {
					note = said;
					noteAt = System.currentTimeMillis();
				}
			};
			actions.put(a.label, run);
			addRenderableWidget(Button.builder(Component.literal(a.label), b -> run.run())
					.bounds(px + PAD, y, pw - PAD * 2, 16).build());
			y += ROW;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, width, height, 0x90000000);
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.fillGradient(px + 1, py + 1, px + pw - 1, py + HEADER - 4, 0x22FFFFFF, 0x00FFFFFF);
		g.outline(px, py, pw, ph, Theme.BORDER);
		g.fill(px + PAD, py + 7, px + PAD + 2, py + 17, Theme.ACCENT);
		g.text(font, name, px + PAD + 6, py + 8, Theme.TEXT, true);
		if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3000) {
			g.centeredText(font, note, width / 2, py + ph + 4, Theme.ACCENT);
		}
		super.extractRenderState(g, mx, my, pt);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Presses the button with this label (smoke test). */
	public boolean pressForTest(String label) {
		Runnable r = actions.get(label);
		if (r == null) {
			return false;
		}
		r.run();
		return true;
	}
}
