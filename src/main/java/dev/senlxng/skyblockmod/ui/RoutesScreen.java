package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.mining.Mineshafts;
import dev.senlxng.skyblockmod.mining.MiningRoute;
import dev.senlxng.skyblockmod.module.impl.MiningRoutesModule;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Routes menu ({@code /polychrome routes}): your own routes, the ones
 * for where you are first. Show one, switch ordered/static, delete (second click), or import any shared code from the clipboard.
 * Only changes what's drawn; it never sends anything.
 */
public final class RoutesScreen extends Screen {
	private static final int ROW = 26;
	private static final int HEADER = 52;
	private static final int FOOTER = 28;
	private static final int PAD = 6;
	private static final long ARM_MS = 3000;
	private static final int HERE = 0xFF55FF55;

	private final MiningRoutesModule module;
	/** Button label -> action (smoke test clicks through these). */
	private final Map<String, Runnable> actions = new HashMap<>();
	private String query = "";
	private boolean searchFocused;
	private int first;
	private int visibleRows;
	private int px;
	private int py;
	private int pw;
	private int ph;
	private String armed;
	private long armedAt;
	private String note = "";
	private long noteAt;
	private List<Row> rows = List.of();

	/** One line of the list. */
	private record Row(String key, MiningRoute route, boolean here) {
	}

	public RoutesScreen(MiningRoutesModule module) {
		super(Component.literal("Routes"));
		this.module = module;
	}

	private boolean isHere(MiningRoute r) {
		if (!r.area.isEmpty()) {
			return Mineshafts.fits(r.area, module.shaft());
		}
		return !r.island.isEmpty() && r.island.equals(SkyblockContext.islandName());
	}

	private boolean matches(MiningRoute r) {
		if (query.isBlank()) {
			return true;
		}
		String hay = (r.name + " " + Mineshafts.displayName(r.area) + " " + r.island + " " + r.by)
				.toLowerCase(Locale.ROOT);
		for (String w : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
			if (!hay.contains(w)) {
				return false;
			}
		}
		return true;
	}

	private List<Row> buildRows() {
		List<Row> out = new ArrayList<>();
		for (String n : module.names()) {
			MiningRoute r = module.savedRoute(n);
			if (r != null && matches(r)) {
				out.add(new Row("mine:" + n, r, isHere(r)));
			}
		}
		out.sort(Comparator.comparing((Row r) -> !r.here).thenComparing(r -> r.route.name,
				String.CASE_INSENSITIVE_ORDER));
		return out;
	}

	@Override
	protected void init() {
		actions.clear();
		rows = buildRows();
		pw = Math.min(width - 16, 400);
		int maxRows = Math.max(1, (height - 24 - HEADER - FOOTER) / ROW);
		visibleRows = Math.max(1, Math.min(Math.max(rows.size(), 3), maxRows));
		first = Math.max(0, Math.min(first, rows.size() - visibleRows));
		ph = HEADER + visibleRows * ROW + FOOTER;
		px = (width - pw) / 2;
		py = (height - ph) / 2;

		// Search
		int ty = py + 30;
		EditBox search = new EditBox(font, px + PAD, ty, pw - PAD * 2, 16, Component.literal("Search"));
		search.setHint(Component.literal("Search: jade, topaz, tunnels..."));
		search.setValue(query);
		search.setResponder(t -> {
			if (!t.equals(query)) {
				query = t;
				first = 0;
				searchFocused = true;
				rebuildWidgets();
			}
		});
		addRenderableWidget(search);
		if (searchFocused) {
			setInitialFocus(search);
			search.moveCursorToEnd(false);
		}

		int y = py + HEADER;
		for (int i = first; i < Math.min(rows.size(), first + visibleRows); i++) {
			Row r = rows.get(i);
			int bx = px + pw - PAD;
			bx = rowButton(r, "Delete", bx, y, 44, () -> say(module.delete(r.route.name)), true);
			bx = rowButton(r, r.route.ordered ? "Ordered" : "Static", bx, y, 50, () -> {
				module.setOrdered(r.route, !r.route.ordered);
				say("\"" + r.route.name + "\" is now " + (r.route.ordered ? "ordered: a few points at a time with a line to the next"
						: "static: every point at once"));
			}, false);
			if (module.shaft() != null && !Mineshafts.fits(r.route.area, module.shaft())) {
				bx = rowButton(r, "Use here", bx, y, 52, () -> say(module.linkToShaft(r.route)), false);
			}
			rowButton(r, module.current() == r.route ? "Hide" : "Show", bx, y, 38, () -> toggleShow(r), false);
			y += ROW;
		}

		int fy = py + ph - FOOTER + 6;
		int bw = (pw - PAD * 2 - 8) / 3;
		button("Import clipboard", px + PAD, fy, bw, () -> say(module.importClipboard(minecraft, null)));
		button("New route", px + PAD + bw + 4, fy, bw, () -> say(module.newRoute()));
		button("Close", px + PAD + (bw + 4) * 2, fy, bw, this::onClose);
	}

	private void toggleShow(Row r) {
		if (module.current() == r.route) {
			module.newRoute();
			say("Route hidden");
		} else {
			say(module.showSaved(r.route.name));
		}
	}

	private int rowButton(Row r, String label, int right, int y, int w, Runnable run, boolean risky) {
		String key = label + " " + r.key;
		boolean isArmed = key.equals(armed) && System.currentTimeMillis() - armedAt < ARM_MS;
		Runnable act = () -> {
			if (risky && !isArmedNow(key)) {
				armed = key;
				armedAt = System.currentTimeMillis();
				return;
			}
			armed = null;
			run.run();
		};
		actions.put(label + " " + r.route.name, act);
		addRenderableWidget(Button.builder(Component.literal(isArmed ? "Sure?" : label), b -> {
			act.run();
			rebuildWidgets();
		}).bounds(right - w, y + 5, w, 16).build());
		return right - w - 3;
	}

	private boolean isArmedNow(String key) {
		return key.equals(armed) && System.currentTimeMillis() - armedAt < ARM_MS;
	}

	private void button(String label, int x, int y, int w, Runnable run) {
		actions.put(label, run);
		addRenderableWidget(Button.builder(Component.literal(label), b -> {
			run.run();
			if (minecraft != null && minecraft.gui.screen() == this) {
				rebuildWidgets();
			}
		}).bounds(x, y, w, 16).build());
	}

	private void say(String text) {
		note = text;
		noteAt = System.currentTimeMillis();
	}

	@Override
	public void tick() {
		if (armed != null && System.currentTimeMillis() - armedAt >= ARM_MS) {
			armed = null;
			rebuildWidgets();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, width, height, 0x90000000);
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.fillGradient(px + 1, py + 1, px + pw - 1, py + 26, 0x22FFFFFF, 0x00FFFFFF);
		g.outline(px, py, pw, ph, Theme.BORDER);
		g.fill(px + PAD, py + 7, px + PAD + 2, py + 25, Theme.ACCENT);
		g.text(font, "Routes", px + PAD + 6, py + 7, Theme.TEXT, true);
		g.text(font, status(), px + PAD + 6, py + 17, Theme.TEXT_DIM, true);
		g.fill(px + 1, py + HEADER - 2, px + pw - 1, py + HEADER - 1, Theme.SEPARATOR);

		int y = py + HEADER;
		if (rows.isEmpty()) {
			String empty = !query.isBlank() ? "Nothing matches \"" + query.trim() + "\""
					: "No routes yet: mark blocks with " + module.keyName() + ", or copy a shared route and Import it";
			g.centeredText(font, font.plainSubstrByWidth(empty, pw - 12), px + pw / 2, y + 8, Theme.TEXT_DIM);
		}
		for (int i = first; i < Math.min(rows.size(), first + visibleRows); i++) {
			Row r = rows.get(i);
			boolean hover = mx >= px + 2 && mx < px + pw - 2 && my >= y && my < y + ROW;
			boolean showing = module.current() == r.route;
			g.fill(px + 2, y + 1, px + pw - 2, y + ROW - 1, hover ? Theme.CARD_HOVER : Theme.CARD);
			if (showing) {
				g.fill(px + 2, y + 1, px + 4, y + ROW - 1, Theme.ACCENT);
			}
			int textRight = px + pw - PAD - 200;
			int tx = px + PAD + 4;
			String name = font.plainSubstrByWidth(r.route.name, textRight - tx);
			g.text(font, name, tx, y + 4, Theme.TEXT, true);
			if (r.here) {
				int hx = tx + font.width(name) + 5;
				if (hx + font.width("● here") < textRight) {
					g.text(font, "● here", hx, y + 4, HERE, true);
				}
			}
			g.text(font, font.plainSubstrByWidth(sub(r), textRight - tx), tx, y + 15, Theme.TEXT_DISABLED, false);
			y += ROW;
		}
		if (rows.size() > visibleRows) {
			String more = (first + 1) + "–" + Math.min(rows.size(), first + visibleRows) + " of " + rows.size() + " · scroll";
			g.text(font, more, px + pw - PAD - font.width(more), py + 7, Theme.TEXT_DISABLED, true);
		}
		if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 5000) {
			String n = font.plainSubstrByWidth(note, pw - 8);
			g.fill(px, py + ph + 3, px + pw, py + ph + 17, Theme.PANEL);
			g.centeredText(font, n, px + pw / 2, py + ph + 6, Theme.ACCENT);
		}
		super.extractRenderState(g, mx, my, pt);
	}

	private String sub(Row r) {
		MiningRoute m = r.route;
		StringBuilder b = new StringBuilder();
		b.append(m.size()).append(m.size() == 1 ? " point" : " points");
		if (!m.area.isEmpty()) {
			b.append(" · ").append(Mineshafts.displayName(m.area)).append(" Mineshaft");
		} else if (!m.island.isEmpty()) {
			b.append(" · ").append(m.island);
		}
		if (!m.ordered) {
			b.append(" · static");
		}
		if (!m.by.isEmpty()) {
			b.append(" · by ").append(m.by);
		}
		return b.toString();
	}

	private String status() {
		String shaft = module.shaft();
		MiningRoute cur = module.current();
		String showing = cur.size() == 0 ? "no route shown"
				: "showing " + (cur.name.isEmpty() ? "an unsaved route" : cur.name);
		if (shaft != null) {
			return "In " + Mineshafts.displayName(shaft) + " Mineshaft · " + showing;
		}
		String island = SkyblockContext.islandName();
		return (island == null || island.isEmpty() ? "" : island + " · ") + showing;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		int max = Math.max(0, rows.size() - visibleRows);
		int next = Math.max(0, Math.min(max, first - (int) Math.signum(sy)));
		if (next != first) {
			first = next;
			searchFocused = false;
			rebuildWidgets();
		}
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---- smoke test ----

	/** Clicks a button by its label ("Show Jade 1", "Import clipboard"); false if there's none. */
	public boolean clickForTest(String label) {
		Runnable r = actions.get(label);
		if (r == null) {
			return false;
		}
		r.run();
		rebuildWidgets();
		return true;
	}

	public int rowCountForTest() {
		return rows.size();
	}

	public String noteForTest() {
		return note;
	}
}
