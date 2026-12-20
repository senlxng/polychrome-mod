package dev.senlxng.skyblockmod.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.ActType;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Action;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Branch;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.CondType;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Condition;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Slot;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.impl.HotkeyRulesModule;
import dev.senlxng.skyblockmod.skyblock.Island;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The Rule Hotkeys block editor ({@code /polychrome hotkeys}), drawn like Scratch: a yellow
 * "when [key] pressed" hat, orange if / else if / else blocks, green condition blocks with a white
 * slot to type in, pink action blocks ("send command /[...]"). Click a block's ▾ to change what
 * it is, a white slot to type, ✕ to remove, + to add. The block that would run right now glows.
 * Only edits rules; it never sends anything unless you click "Run now".
 */
public final class HotkeyRulesScreen extends Screen {
	// Scratch-like block colours
	private static final int HAT = 0xFFE6A800;
	private static final int CONTROL = 0xFFE68A00;
	private static final int COND = 0xFF4CA64C;
	private static final int COND_NOT = 0xFF2F7D7D;
	private static final int ACTION = 0xFFC2479F;
	private static final int SLOT_BG = 0xFFFFFFFF;
	private static final int SLOT_TEXT = 0xFF303030;
	private static final int GLOW = 0xFFFFF27A;

	private static final int HEADER = 28;
	private static final int LIST_W = 132;
	private static final int LIST_ROW = 20;
	private static final int PAD = 6;
	private static final int LINE = 16;
	private static final int ARM = 12;
	private static final int DROP_ROW = 12;
	private static final int DROP_MAX = 12;
	private static final long ARM_MS = 3000;

	private final HotkeyRulesModule module;
	private final Screen parent;

	private int px, py, pw, ph;
	private int cx, cy, cw, ch; // canvas
	private int listFirst;
	private int selected;
	private float scroll;
	private int contentH;
	private boolean dirty = true;
	private final List<Piece> pieces = new ArrayList<>();
	private final Map<String, Piece> byId = new HashMap<>();

	/** Text being typed into a white slot. */
	private EditBox editor;
	private Piece editing;
	private Consumer<String> editTarget;
	/** Waiting for a key press for this slot. */
	private IntConsumer listening;
	private String listeningId;
	/** Open ▾ list. */
	private List<String> dropItems;
	private IntConsumer dropPick;
	private int dropX, dropY, dropW, dropFirst;
	private String armed;
	private long armedAt;
	private int glowIndex = -1;
	private int ticks;
	private String note = "";
	private long noteAt;

	/** One drawn thing: a block background, a label, a slot or a button. */
	private record Piece(String id, int kind, int x, int y, int w, int h, int color, String text, Runnable click) {
	}

	private static final int BLOCK = 0, LABEL = 1, SLOT = 2, DROP = 3, BUTTON = 4, MINI = 5;

	public HotkeyRulesScreen(HotkeyRulesModule module, Screen parent) {
		super(Component.literal("Rule Hotkeys"));
		this.module = module;
		this.parent = parent;
	}

	// ------------------------------------------------------------------ layout

	@Override
	protected void init() {
		pw = Math.min(width - 12, 560);
		ph = Math.min(height - 12, 330);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		cx = px + LIST_W + PAD;
		cy = py + HEADER + 22;
		cw = pw - LIST_W - PAD * 2;
		ch = ph - HEADER - 22 - PAD;
		stopEditing();
		dirty = true;
	}

	private List<HotkeyRule> rules() {
		return module.rules();
	}

	private HotkeyRule rule() {
		List<HotkeyRule> r = rules();
		if (r.isEmpty()) {
			return null;
		}
		selected = Math.max(0, Math.min(selected, r.size() - 1));
		return r.get(selected);
	}

	private void changed() {
		module.changed();
		dirty = true;
		ticks = 9; // re-check the glow soon
	}

	/** Lays the script of the selected rule out as pieces (canvas coordinates, unscrolled). */
	private void layout() {
		dirty = false;
		pieces.clear();
		byId.clear();
		HotkeyRule r = rule();
		if (r == null) {
			contentH = 0;
			return;
		}
		int x0 = cx + 2;
		int right = cx + cw - 4;
		int y = cy + 2;

		// Hat: when [key] is pressed
		Flow f = new Flow(x0 + 6, right - 6, y + 4);
		f.label("when key");
		f.slot("key", keyName(r.key), 0, () -> listen("key", k -> r.key = k));
		f.label("is pressed");
		f.label("·");
		f.label("name");
		f.slot("name", r.name, 0, () -> edit("name", r.name, v -> r.name = v.isBlank() ? "Hotkey" : v));
		int hatH = f.height() + 8;
		addFirst(new Piece("hat", BLOCK, x0, y, right - x0, hatH, HAT, "hat", null));
		f.flush();
		y += hatH + 2;

		// if / else if
		int start = y;
		for (int i = 0; i < r.branches.size(); i++) {
			Branch b = r.branches.get(i);
			y = branchHeader(r, b, i, x0, right, y);
			y = actionBlock(b.action, "do" + i, x0 + ARM, right, y, i == glowIndex);
		}
		// else
		Flow e = new Flow(x0 + 6, right - 6, y + 4);
		e.label(r.branches.isEmpty() ? "always" : "else");
		int eh = e.height() + 8;
		addFirst(new Piece("else", BLOCK, x0, y, right - x0, eh, CONTROL, "", null));
		e.flush();
		y += eh;
		y = actionBlock(r.otherwise, "else", x0 + ARM, right, y, glowIndex == r.branches.size());
		// foot of the C, then the arm down the left side
		pieces.add(new Piece("foot", BLOCK, x0, y, right - x0, 8, CONTROL, "", null));
		pieces.add(0, new Piece("arm", BLOCK, x0, start, ARM, y - start, CONTROL, "", null));
		y += 12;
		if (r.branches.size() < HotkeyRule.MAX_BRANCHES) {
			String t = r.branches.isEmpty() ? "+ add \"if\"" : "+ add \"else if\"";
			button("add-branch", t, x0, y, () -> {
				Branch nb = new Branch();
				nb.conditions.add(new Condition(CondType.ON_SKYBLOCK, false, ""));
				r.branches.add(nb);
				changed();
			});
			y += 18;
		}
		contentH = y - cy + 4;
	}

	private int branchHeader(HotkeyRule r, Branch b, int i, int x0, int right, int y) {
		int bx = right - 6 - 3 * 13;
		Flow f = new Flow(x0 + 6, bx - 4, y + 4);
		f.label(i == 0 ? "if" : "else if");
		for (int c = 0; c < b.conditions.size(); c++) {
			if (c > 0) {
				f.mini("andor" + i + "." + c, b.any ? "or" : "and", 0xFF7A4A00, () -> {
					b.any = !b.any;
					changed();
				});
			}
			condition(f, b, b.conditions.get(c), i, c);
		}
		if (b.conditions.size() < HotkeyRule.MAX_CONDITIONS) {
			f.mini("addcond" + i, "+", 0xFF7A4A00, () -> openDrop(condLabels(), f.x("addcond" + i), f.y("addcond" + i), t -> {
				b.conditions.add(new Condition(CondType.values()[t], false, CondType.values()[t].defaultValue()));
				changed();
			}));
		}
		f.label(b.conditions.isEmpty() ? "(always)" : "then");
		int h = f.height() + 8;
		addFirst(new Piece("if" + i, BLOCK, x0, y, right - x0, h, CONTROL, "", null));
		f.flush();
		// up / down / delete
		int by = y + 4;
		mini("up" + i, "↑", bx, by, i > 0 ? 0xFF7A4A00 : 0x807A4A00, () -> {
			if (i > 0) {
				r.branches.add(i - 1, r.branches.remove(i));
				changed();
			}
		});
		mini("down" + i, "↓", bx + 13, by, i < r.branches.size() - 1 ? 0xFF7A4A00 : 0x807A4A00, () -> {
			if (i < r.branches.size() - 1) {
				r.branches.add(i + 1, r.branches.remove(i));
				changed();
			}
		});
		mini("delbranch" + i, "✕", bx + 26, by, 0xFF8A2020, () -> {
			r.branches.remove(i);
			changed();
		});
		return y + h;
	}

	private void condition(Flow f, Branch b, Condition c, int i, int ci) {
		String id = "c" + i + "." + ci;
		int color = c.not ? COND_NOT : COND;
		f.begin(color);
		f.mini(id + ".not", c.not ? "not" : "is", c.not ? 0xFF1C5050 : 0xFF2E6E2E, () -> {
			c.not = !c.not;
			changed();
		});
		f.drop(id + ".type", c.type.label, () -> openDrop(condLabels(), f.x(id + ".type"), f.y(id + ".type"), t -> {
			c.setType(CondType.values()[t]);
			changed();
		}));
		valueSlot(f, id, c.type.slot, c.value, v -> c.value = v);
		if (!c.type.suffix.isEmpty()) {
			f.label(c.type.suffix);
		}
		f.mini(id + ".x", "✕", 0xFF8A2020, () -> {
			b.conditions.remove(c);
			changed();
		});
		f.end();
	}

	private int actionBlock(Action a, String id, int x0, int right, int y, boolean glow) {
		Flow f = new Flow(x0 + 8, right - 6, y + 4);
		f.drop(id + ".type", a.type.label, () -> openDrop(actLabels(), f.x(id + ".type"), f.y(id + ".type"), t -> {
			a.setType(ActType.values()[t]);
			changed();
		}));
		String shown = a.type == ActType.COMMAND ? a.command() : a.value;
		valueSlot(f, id, a.type.slot, shown, v -> a.value = a.type == ActType.COMMAND ? noSlash(v) : v);
		int h = f.height() + 8;
		if (glow) {
			addFirst(new Piece(id + ".glow", BLOCK, x0 - 2, y - 1, right - x0 + 3, h + 3, GLOW, "", null));
		}
		addFirst(new Piece(id, BLOCK, x0, y + 1, right - x0 - 1, h, ACTION, "notch", null));
		f.flush();
		return y + h + 2;
	}

	private void valueSlot(Flow f, String id, Slot slot, String value, Consumer<String> set) {
		switch (slot) {
			case TEXT -> f.slot(id + ".v", value, id.startsWith("do") || id.startsWith("else") ? -1 : 0,
					() -> edit(id + ".v", value, set));
			case NUMBER -> f.slot(id + ".v", value, 0, () -> edit(id + ".v", value, v -> set.accept(v.replaceAll("[^0-9]", ""))));
			case KEY -> f.slot(id + ".v", keyName(parseKey(value)), 0,
					() -> listen(id + ".v", k -> set.accept(String.valueOf(k))));
			case ISLAND -> f.dropSlot(id + ".v", value, () -> {
				List<String> names = islandNames();
				openDrop(names, f.x(id + ".v"), f.y(id + ".v"), t -> {
					set.accept(names.get(t));
					changed();
				});
			});
			case FEATURE -> f.dropSlot(id + ".v", featureName(value), () -> {
				List<Module> mods = features();
				List<String> names = new ArrayList<>();
				for (Module m : mods) {
					names.add(m.name);
				}
				openDrop(names, f.x(id + ".v"), f.y(id + ".v"), t -> {
					set.accept(mods.get(t).id);
					changed();
				});
			});
			default -> {
			}
		}
	}

	private static String noSlash(String v) {
		String t = v.stripLeading();
		while (t.startsWith("/")) {
			t = t.substring(1);
		}
		return t;
	}

	private static int parseKey(String v) {
		try {
			return Integer.parseInt(v.trim());
		} catch (RuntimeException e) {
			return HotkeyRule.NO_KEY;
		}
	}

	private void addFirst(Piece p) {
		pieces.add(p);
	}

	private void button(String id, String text, int x, int y, Runnable click) {
		Piece p = new Piece(id, BUTTON, x, y, font.width(text) + 10, 14, 0, text, click);
		pieces.add(p);
		byId.put(id, p);
	}

	private void mini(String id, String text, int x, int y, int color, Runnable click) {
		Piece p = new Piece(id, MINI, x, y, 12, 12, color, text, click);
		pieces.add(p);
		byId.put(id, p);
	}

	/**
	 * Places words, slots and condition blocks left to right, wrapping to a new line when the row
	 * is full. Pieces are kept until {@link #flush()} so the block behind them is drawn first.
	 */
	private final class Flow {
		final int left, right;
		int x, y, lineTop;
		int lastX, lastY;
		final List<Piece> held = new ArrayList<>();
		int groupStart = -1, groupColor, groupX, groupY;

		Flow(int left, int right, int y) {
			this.left = left;
			this.right = right;
			this.x = left;
			this.y = y;
			this.lineTop = y;
		}

		private void place(Piece p) {
			held.add(p);
			lastX = p.x;
			lastY = p.y + p.h;
			if (p.id != null) {
				byId.put(p.id, p);
			}
		}

		private int take(int w) {
			if (x + w > right && x > left) {
				x = left + 8;
				y += LINE;
			}
			int at = x;
			x += w + 3;
			return at;
		}

		void label(String t) {
			int w = font.width(t);
			int at = take(w);
			place(new Piece(null, LABEL, at, y, w, 12, 0, t, null));
		}

		/** A white slot; {@code fill = -1} stretches to the end of the row. */
		void slot(String id, String t, int fill, Runnable click) {
			String shown = t.isEmpty() ? " " : t;
			int w = Math.max(18, font.width(shown) + 8);
			if (fill < 0) {
				w = Math.max(w, right - x - 2);
			}
			w = Math.min(w, right - left - 10);
			int at = take(w);
			place(new Piece(id, SLOT, at, y, w, 12, SLOT_BG, shown, click));
		}

		/** A white slot with a ▾ (a list to pick from). */
		void dropSlot(String id, String t, Runnable click) {
			String shown = t + " ▾";
			int w = Math.min(font.width(shown) + 8, right - left - 10);
			int at = take(w);
			place(new Piece(id, SLOT, at, y, w, 12, SLOT_BG, shown, click));
		}

		/** The block's own name with a ▾ (changes what kind of block it is). */
		void drop(String id, String t, Runnable click) {
			String shown = t + " ▾";
			int w = font.width(shown) + 4;
			int at = take(w);
			place(new Piece(id, DROP, at, y, w, 12, 0, shown, click));
		}

		void mini(String id, String t, int color, Runnable click) {
			int w = Math.max(12, font.width(t) + 6);
			int at = take(w);
			place(new Piece(id, MINI, at, y, w, 12, color, t, click));
		}

		/** Starts a condition block (drawn behind what follows until {@link #end()}). */
		void begin(int color) {
			if (x + 60 > right && x > left) {
				x = left + 8;
				y += LINE;
			}
			x += 4;
			groupStart = held.size();
			groupColor = color;
			groupX = x - 4;
			groupY = y;
		}

		void end() {
			int minX = groupX, maxX = x - 3 + 4;
			int minY = groupY, maxY = y + 12;
			for (int i = groupStart; i < held.size(); i++) {
				Piece p = held.get(i);
				minX = Math.min(minX, p.x - 4);
				maxX = Math.max(maxX, p.x + p.w + 4);
				maxY = Math.max(maxY, p.y + p.h);
			}
			// one rounded-ish block per line it covers
			held.add(groupStart, new Piece("cond", BLOCK, minX, minY - 2, maxX - minX, maxY - minY + 4, groupColor, "cond", null));
			x += 5;
			groupStart = -1;
		}

		int x(String id) {
			Piece p = byId.get(id);
			return p == null ? lastX : p.x;
		}

		int y(String id) {
			Piece p = byId.get(id);
			return p == null ? lastY : p.y + p.h;
		}

		int height() {
			return y - lineTop + 12;
		}

		void flush() {
			pieces.addAll(held);
			held.clear();
		}
	}

	// ------------------------------------------------------------------ lists

	private static List<String> condLabels() {
		List<String> out = new ArrayList<>();
		for (CondType t : CondType.values()) {
			out.add(t.label + (t.slot == Slot.NONE ? "" : " …") + (t.suffix.isEmpty() ? "" : " " + t.suffix));
		}
		return out;
	}

	private static List<String> actLabels() {
		List<String> out = new ArrayList<>();
		for (ActType t : ActType.values()) {
			out.add(t.label + (t.slot == Slot.NONE ? "" : " …"));
		}
		return out;
	}

	private static List<String> islandNames() {
		List<String> out = new ArrayList<>();
		for (Island i : Island.values()) {
			if (i != Island.NONE && i != Island.UNKNOWN) {
				out.add(i.displayName);
			}
		}
		return out;
	}

	private List<Module> features() {
		List<Module> out = new ArrayList<>();
		for (Module m : ModuleManager.all()) {
			if (m != module) {
				out.add(m);
			}
		}
		out.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
		return out;
	}

	private static String featureName(String id) {
		if (id.isBlank()) {
			return "pick one";
		}
		Module m = HotkeyRulesModule.findModule(id);
		return m == null ? id : m.name;
	}

	private static String keyName(int key) {
		if (key == HotkeyRule.NO_KEY) {
			return "none";
		}
		return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString();
	}

	// ------------------------------------------------------------------ editing

	private void edit(String id, String value, Consumer<String> target) {
		stopEditing();
		Piece p = byId.get(id);
		if (p == null) {
			return;
		}
		int sy = p.y - Math.round(scroll);
		int w = Math.max(p.w, 90);
		w = Math.min(w, cx + cw - p.x - 2);
		editor = new EditBox(font, p.x, sy - 2, w, 16, Component.literal("Value"));
		editor.setMaxLength(HotkeyRule.MAX_TEXT);
		editor.setValue(value);
		editor.setResponder(v -> {
			editTarget.accept(HotkeyRule.clean(v));
			module.changed();
		});
		editing = p;
		editTarget = target;
		addRenderableWidget(editor);
		setFocused(editor);
		editor.setFocused(true);
		editor.moveCursorToEnd(false);
	}

	private void stopEditing() {
		if (editor != null) {
			removeWidget(editor);
			editor = null;
			editing = null;
			editTarget = null;
			dirty = true;
		}
	}

	private void listen(String id, IntConsumer target) {
		stopEditing();
		listening = target;
		listeningId = id;
	}

	private void openDrop(List<String> items, int x, int y, IntConsumer pick) {
		stopEditing();
		dropItems = items;
		dropPick = pick;
		int w = 60;
		for (String s : items) {
			w = Math.max(w, font.width(s) + 10);
		}
		dropW = Math.min(w, width - 8);
		dropX = Math.max(4, Math.min(x, width - dropW - 4));
		int sy = y - Math.round(scroll) + 1;
		int h = Math.min(items.size(), DROP_MAX) * DROP_ROW + 4;
		dropY = sy + h > height - 4 ? Math.max(4, sy - h - 14) : sy;
		dropFirst = 0;
	}

	private void closeDrop() {
		dropItems = null;
		dropPick = null;
	}

	private void say(String text) {
		note = text;
		noteAt = System.currentTimeMillis();
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void tick() {
		HotkeyRule r = rule();
		if (r != null && minecraft != null && ++ticks >= 10) {
			ticks = 0;
			int g = module.preview(minecraft, r);
			if (g != glowIndex) {
				glowIndex = g;
				dirty = true;
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		if (dirty) {
			layout();
		}
		g.fill(0, 0, width, height, 0x90000000);
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.fillGradient(px + 1, py + 1, px + pw - 1, py + 24, 0x22FFFFFF, 0x00FFFFFF);
		g.outline(px, py, pw, ph, Theme.BORDER);
		g.fill(px + PAD, py + 6, px + PAD + 2, py + 23, Theme.ACCENT);
		g.text(font, "Rule Hotkeys", px + PAD + 6, py + 6, Theme.TEXT, true);
		boolean fresh = !note.isEmpty() && System.currentTimeMillis() - noteAt < 5000 && listening == null;
		g.text(font, font.plainSubstrByWidth(subtitle(), pw - PAD * 2 - 60), px + PAD + 6, py + 16,
				fresh ? Theme.ACCENT : Theme.TEXT_DIM, false);
		drawButton(g, "Done", px + pw - PAD - 40, py + 6, 40, mx, my);
		g.fill(px + 1, py + HEADER - 1, px + pw - 1, py + HEADER, Theme.SEPARATOR);

		drawList(g, mx, my);
		drawToolbar(g, mx, my);

		g.enableScissor(cx, cy, cx + cw, cy + ch);
		int off = Math.round(scroll);
		boolean popup = dropItems != null;
		if (rule() == null) {
			g.centeredText(font, "No hotkeys yet: press \"+ New hotkey\"", cx + cw / 2, cy + 20, Theme.TEXT_DIM);
			g.centeredText(font, "Each one: when a key is pressed, if your blocks fit, send a command", cx + cw / 2, cy + 34,
					Theme.TEXT_DISABLED);
		}
		for (Piece p : pieces) {
			int y = p.y - off;
			if (y > cy + ch || y + p.h < cy) {
				continue;
			}
			boolean hover = !popup && p.click != null && mx >= p.x && mx < p.x + p.w && my >= y && my < y + p.h
					&& my >= cy && my < cy + ch;
			drawPiece(g, p, y, hover);
		}
		g.disableScissor();
		if (contentH > ch) {
			int barH = Math.max(12, ch * ch / contentH);
			int barY = cy + Math.round((ch - barH) * (scroll / Math.max(1, contentH - ch)));
			g.fill(cx + cw - 2, barY, cx + cw, barY + barH, 0x80FFFFFF);
		}
		super.extractRenderState(g, mx, my, pt);
		if (dropItems != null) {
			g.nextStratum();
			drawDrop(g, mx, my);
		}
	}

	private String subtitle() {
		if (listening != null) {
			return "Press a key for the slot… (Esc = keep, Backspace = none)";
		}
		if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 5000) {
			return note;
		}
		HotkeyRule r = rule();
		if (r == null) {
			return "Your own keys with if / else blocks";
		}
		String last = module.lastResult();
		if (!last.isEmpty()) {
			return "Last: " + last;
		}
		return "Glowing block = what this key does right now";
	}

	private void drawList(GuiGraphicsExtractor g, int mx, int my) {
		int lx = px + PAD;
		int ly = py + HEADER + 4;
		int rows = listRows();
		List<HotkeyRule> rs = rules();
		listFirst = Math.max(0, Math.min(listFirst, Math.max(0, rs.size() - rows)));
		for (int i = listFirst; i < Math.min(rs.size(), listFirst + rows); i++) {
			HotkeyRule r = rs.get(i);
			int y = ly + (i - listFirst) * LIST_ROW;
			boolean hover = mx >= lx && mx < lx + LIST_W - 4 && my >= y && my < y + LIST_ROW - 2;
			g.fill(lx, y, lx + LIST_W - 4, y + LIST_ROW - 2, i == selected ? 0xC0302030 : hover ? Theme.CARD_HOVER : Theme.CARD);
			if (i == selected) {
				g.fill(lx, y, lx + 2, y + LIST_ROW - 2, Theme.ACCENT);
			}
			String k = "[" + keyName(r.key) + "]";
			int kw = font.width(k);
			int nameW = LIST_W - 4 - 8 - kw - 4;
			g.text(font, font.plainSubstrByWidth(r.name, nameW), lx + 6, y + 5, r.enabled ? Theme.TEXT : Theme.TEXT_DISABLED, true);
			g.text(font, k, lx + LIST_W - 8 - kw, y + 5, r.key == HotkeyRule.NO_KEY ? 0xFFFF7070 : Theme.TEXT_DIM, false);
		}
		if (rs.size() > rows) {
			String more = (listFirst + 1) + "–" + Math.min(rs.size(), listFirst + rows) + " of " + rs.size();
			g.text(font, more, lx + 2, ly + rows * LIST_ROW, Theme.TEXT_DISABLED, false);
		}
		int by = py + ph - PAD - 16;
		drawButton(g, "+ New hotkey", lx, by, LIST_W - 4, mx, my);
		g.fill(px + LIST_W + 1, py + HEADER + 2, px + LIST_W + 2, py + ph - PAD, Theme.SEPARATOR);
	}

	private int listRows() {
		return Math.max(1, (ph - HEADER - 8 - 24 - 10) / LIST_ROW);
	}

	/** Buttons above the canvas: on/off, run now, copy, delete. */
	private void drawToolbar(GuiGraphicsExtractor g, int mx, int my) {
		HotkeyRule r = rule();
		if (r == null) {
			return;
		}
		int y = py + HEADER + 3;
		int x = cx;
		for (String b : toolbar(r)) {
			int w = font.width(b) + 10;
			drawButton(g, b, x, y, w, mx, my);
			x += w + 3;
		}
	}

	private List<String> toolbar(HotkeyRule r) {
		boolean sure = "delete".equals(armed) && System.currentTimeMillis() - armedAt < ARM_MS;
		return List.of(r.enabled ? "On" : "Off", "Run now", "Copy", sure ? "Sure? Delete" : "Delete");
	}

	private void drawButton(GuiGraphicsExtractor g, String text, int x, int y, int w, int mx, int my) {
		boolean hover = dropItems == null && mx >= x && mx < x + w && my >= y && my < y + 16;
		g.fill(x, y, x + w, y + 16, hover ? 0xFF3A2A36 : 0xFF000000);
		g.outline(x, y, w, 16, hover ? Theme.BORDER_FOCUS : Theme.BORDER);
		int color = text.equals("Off") ? 0xFFFF7070 : text.equals("On") ? 0xFF7CFF7C : Theme.TEXT;
		g.centeredText(font, text, x + w / 2, y + 4, color);
	}

	private void drawPiece(GuiGraphicsExtractor g, Piece p, int y, boolean hover) {
		switch (p.kind) {
			case BLOCK -> {
				g.fill(p.x, y, p.x + p.w, y + p.h, p.color);
				if (p.color != GLOW) {
					g.fill(p.x, y + p.h - 1, p.x + p.w, y + p.h, darker(p.color)); // Scratch's darker edge
					g.fill(p.x, y, p.x + p.w, y + 1, lighter(p.color));
				}
				if ("notch".equals(p.text)) {
					g.fill(p.x + 8, y - 1, p.x + 20, y + 1, p.color); // the puzzle tab on top
				} else if ("hat".equals(p.text)) {
					g.fill(p.x, y - 3, p.x + 40, y, p.color); // the hat's bump
				}
			}
			case LABEL -> g.text(font, p.text, p.x, y + 2, Theme.TEXT, true);
			case SLOT -> {
				boolean live = editing != null && editing.id().equals(p.id) || p.id.equals(listeningId) && listening != null;
				g.fill(p.x, y, p.x + p.w, y + p.h, live ? 0xFFFFF3B0 : hover ? 0xFFEFEFEF : SLOT_BG);
				g.outline(p.x, y, p.w, p.h, hover ? 0xFF000000 : 0x40000000);
				String t = p.id.equals(listeningId) && listening != null ? "press a key" : p.text;
				g.text(font, font.plainSubstrByWidth(t, p.w - 6), p.x + 4, y + 2, SLOT_TEXT, false);
			}
			case DROP -> {
				if (hover) {
					g.fill(p.x - 1, y, p.x + p.w, y + p.h, 0x30000000);
				}
				g.text(font, p.text, p.x + 2, y + 2, Theme.TEXT, true);
			}
			case BUTTON -> {
				g.fill(p.x, y, p.x + p.w, y + p.h, hover ? 0xFF3A2A36 : 0xFF1A1A1A);
				g.outline(p.x, y, p.w, p.h, hover ? Theme.BORDER_FOCUS : Theme.ACCENT);
				g.text(font, p.text, p.x + 5, y + 3, Theme.TEXT, true);
			}
			case MINI -> {
				int c = p.color;
				g.fill(p.x, y, p.x + p.w, y + p.h, hover ? lighter(c) : c);
				g.centeredText(font, p.text, p.x + p.w / 2, y + 2, (c >>> 24) < 0xFF ? 0x80FFFFFF : Theme.TEXT);
			}
			default -> {
			}
		}
	}

	private void drawDrop(GuiGraphicsExtractor g, int mx, int my) {
		int rows = Math.min(dropItems.size(), DROP_MAX);
		int h = rows * DROP_ROW + 4;
		g.fill(dropX, dropY, dropX + dropW, dropY + h, 0xF0101010);
		g.outline(dropX, dropY, dropW, h, Theme.ACCENT);
		for (int i = 0; i < rows; i++) {
			int idx = dropFirst + i;
			if (idx >= dropItems.size()) {
				break;
			}
			int y = dropY + 2 + i * DROP_ROW;
			boolean hover = mx >= dropX && mx < dropX + dropW && my >= y && my < y + DROP_ROW;
			if (hover) {
				g.fill(dropX + 1, y, dropX + dropW - 1, y + DROP_ROW, 0x50E85CC8);
			}
			g.text(font, dropItems.get(idx), dropX + 5, y + 2, Theme.TEXT, false);
		}
		if (dropItems.size() > rows) {
			g.fill(dropX + dropW - 2, dropY + 2 + (h - 4) * dropFirst / dropItems.size(), dropX + dropW,
					dropY + 2 + (h - 4) * (dropFirst + rows) / dropItems.size(), 0x80FFFFFF);
		}
	}

	private static int darker(int c) {
		return Theme.lerp(c, 0xFF000000, 0.3f);
	}

	private static int lighter(int c) {
		return Theme.lerp(c | 0xFF000000, 0xFFFFFFFF, 0.2f);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		if (dropItems != null) {
			int rows = Math.min(dropItems.size(), DROP_MAX);
			if (mx >= dropX && mx < dropX + dropW && my >= dropY + 2 && my < dropY + 2 + rows * DROP_ROW) {
				int idx = dropFirst + (int) ((my - dropY - 2) / DROP_ROW);
				IntConsumer pick = dropPick;
				int size = dropItems.size();
				closeDrop();
				if (idx >= 0 && idx < size) {
					pick.accept(idx);
				}
			} else {
				closeDrop();
			}
			return true;
		}
		if (listening != null) {
			listening = null; // a click cancels "press a key"
			listeningId = null;
		}
		if (editor != null && editor.isMouseOver(mx, my)) {
			return super.mouseClicked(event, doubleClick);
		}
		stopEditing();
		// header
		if (inside(mx, my, px + pw - PAD - 40, py + 6, 40, 16)) {
			onClose();
			return true;
		}
		// list
		int lx = px + PAD;
		int ly = py + HEADER + 4;
		if (inside(mx, my, lx, py + ph - PAD - 16, LIST_W - 4, 16)) {
			newRule();
			return true;
		}
		if (mx >= lx && mx < lx + LIST_W - 4 && my >= ly && my < ly + listRows() * LIST_ROW) {
			int idx = listFirst + (int) ((my - ly) / LIST_ROW);
			if (idx < rules().size()) {
				select(idx);
			}
			return true;
		}
		// toolbar
		HotkeyRule r = rule();
		if (r != null && my >= py + HEADER + 3 && my < py + HEADER + 19) {
			int x = cx;
			for (String b : toolbar(r)) {
				int w = font.width(b) + 10;
				if (mx >= x && mx < x + w) {
					toolbarClick(r, b);
					return true;
				}
				x += w + 3;
			}
		}
		// canvas
		if (inside(mx, my, cx, cy, cw, ch)) {
			int off = Math.round(scroll);
			for (int i = pieces.size() - 1; i >= 0; i--) {
				Piece p = pieces.get(i);
				if (p.click != null && mx >= p.x && mx < p.x + p.w && my >= p.y - off && my < p.y - off + p.h) {
					p.click.run();
					return true;
				}
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void toolbarClick(HotkeyRule r, String b) {
		switch (b) {
			case "On", "Off" -> {
				r.enabled = !r.enabled;
				changed();
			}
			case "Run now" -> say(module.press(minecraft, r));
			case "Copy" -> {
				if (rules().size() < HotkeyRulesModule.MAX_RULES) {
					rules().add(selected + 1, r.copy(r.name + " copy"));
					selected++;
					changed();
					say("Copied: give the copy its own key");
				}
			}
			case "Delete" -> {
				armed = "delete";
				armedAt = System.currentTimeMillis();
			}
			case "Sure? Delete" -> {
				armed = null;
				rules().remove(selected);
				selected = Math.max(0, selected - 1);
				scroll = 0;
				changed();
				say("Deleted " + r.name);
			}
			default -> {
			}
		}
	}

	private void newRule() {
		HotkeyRule r = module.addRule();
		if (r == null) {
			say("That's the most hotkeys (" + HotkeyRulesModule.MAX_RULES + ")");
			return;
		}
		select(rules().size() - 1);
		listFirst = Math.max(0, rules().size() - listRows());
		say("New hotkey: click \"none\" to give it a key, then fill in the blocks");
	}

	private void select(int idx) {
		selected = idx;
		scroll = 0;
		armed = null;
		glowIndex = -1;
		ticks = 9;
		dirty = true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (dropItems != null) {
			int max = Math.max(0, dropItems.size() - DROP_MAX);
			dropFirst = Math.max(0, Math.min(max, dropFirst - (int) Math.signum(sy)));
			return true;
		}
		if (mx < cx) {
			listFirst = Math.max(0, Math.min(Math.max(0, rules().size() - listRows()), listFirst - (int) Math.signum(sy)));
			return true;
		}
		stopEditing();
		float max = Math.max(0, contentH - ch);
		scroll = Math.max(0, Math.min(max, scroll - (float) sy * 16));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening != null) {
			int k = event.key();
			if (event.isEscape()) {
				k = Integer.MIN_VALUE;
			} else if (k == InputConstants.KEY_BACKSPACE || k == InputConstants.KEY_DELETE) {
				k = HotkeyRule.NO_KEY;
			}
			IntConsumer target = listening;
			listening = null;
			listeningId = null;
			if (k != Integer.MIN_VALUE) {
				target.accept(k);
				changed();
			}
			return true;
		}
		if (dropItems != null && event.isEscape()) {
			closeDrop();
			return true;
		}
		if (editor != null) {
			boolean enter = event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER;
			if (enter || event.isEscape()) {
				stopEditing();
				return true;
			}
			editor.keyPressed(event);
			return true; // typing never triggers other keys
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (editor != null) {
			return editor.charTyped(event);
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		stopEditing();
		module.changed();
		if (minecraft != null) {
			minecraft.gui.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// ---- smoke test ----

	/** Clicks a block part by id ("add-branch", "addcond0", "do0.type", "c0.0.not"...); false if not there. */
	public boolean clickForTest(String id) {
		if (dirty) {
			layout();
		}
		Piece p = byId.get(id);
		if (p == null || p.click == null) {
			return false;
		}
		p.click.run();
		if (dirty) {
			layout();
		}
		return true;
	}

	/** Picks entry {@code i} of the open ▾ list; false if none is open. */
	public boolean pickForTest(int i) {
		if (dropItems == null || i < 0 || i >= dropItems.size()) {
			return false;
		}
		IntConsumer pick = dropPick;
		closeDrop();
		pick.accept(i);
		layout();
		return true;
	}

	/** Types into the open slot and closes it; false if no slot is being edited. */
	public boolean typeForTest(String text) {
		if (editor == null) {
			return false;
		}
		editor.setValue(text);
		stopEditing();
		layout();
		return true;
	}

	public void toolbarForTest(String label) {
		HotkeyRule r = rule();
		if (r != null) {
			toolbarClick(r, label);
			layout();
		}
	}

	public void newRuleForTest() {
		newRule();
		layout();
	}

	public int pieceCountForTest() {
		return pieces.size();
	}

	public String noteForTest() {
		return note;
	}
}
