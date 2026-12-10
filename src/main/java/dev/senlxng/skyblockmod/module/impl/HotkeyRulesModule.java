package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hotkey.HotkeyFacts;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ButtonSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.price.ItemKeyReader;
import dev.senlxng.skyblockmod.price.PriceKeys;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.HotkeyRulesScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 0.5.14: Rule Hotkeys. Your own keys, each built from Scratch-like blocks: "when [G] is pressed,
 * if &lt;on island Dwarven Mines&gt; and &lt;holding drill&gt; send /warp forge, else ...". Any
 * command can go in a block. One press = at most one action (the first "if" that fits), with a
 * half-second gap between actions: no waits, repeats or chains (Hypixel rules). Edited in
 * {@link HotkeyRulesScreen} ({@code /polychrome hotkeys}).
 */
public final class HotkeyRulesModule extends Module implements TickListener {
	private static final long MIN_GAP_MS = 500;
	public static final int MAX_RULES = 40;

	private final List<HotkeyRule> rules = new ArrayList<>();
	private boolean[] wasDown = new boolean[0];
	private final KeySetting editorKey;
	private final BooleanSetting feedback;
	private final LiveFacts facts = new LiveFacts();
	private long lastRun;
	private boolean editorWasDown = true;
	/** Last thing a key did (shown in the editor, read by the smoke test). */
	private String lastResult = "";

	public HotkeyRulesModule() {
		super("hotkey_rules", "Rule Hotkeys",
				"Your own keys with if / else blocks like Scratch: any /command, only when your rules fit", Category.UTILITIES);
		add(new ButtonSetting("open_editor", "Block editor", "Make and change your hotkeys (/polychrome hotkeys)",
				"Open editor", this::openEditor));
		editorKey = add(new KeySetting("editor_key", "Editor key", "Opens the block editor", KeySetting.NONE));
		feedback = add(new BooleanSetting("feedback", "Show what ran",
				"A short line above the hotbar saying which command a key sent", true));
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		wasDown = new boolean[rules.size()];
		java.util.Arrays.fill(wasDown, true); // a key held while turning on doesn't fire
		editorWasDown = true;
	}

	public List<HotkeyRule> rules() {
		return rules;
	}

	/** Call after any change in the editor: saves and resizes the key memory. */
	public void changed() {
		if (wasDown.length != rules.size()) {
			boolean[] next = new boolean[rules.size()];
			java.util.Arrays.fill(next, true);
			wasDown = next;
		}
		ConfigManager.markDirty();
	}

	public String lastResult() {
		return lastResult;
	}

	public void openEditor() {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.setScreen(new HotkeyRulesScreen(this, mc.gui.screen()));
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		Screen screen = mc.gui.screen();
		boolean free = screen == null;
		boolean editorDown = free && editorKey.isBound() && editorKey.isDown(mc.getWindow());
		if (editorDown && !editorWasDown) {
			openEditor();
			editorWasDown = true;
			return;
		}
		editorWasDown = editorDown;
		boolean menu = screen instanceof AbstractContainerScreen<?> && !(screen.getFocused() instanceof EditBox);
		for (int i = 0; i < rules.size() && i < wasDown.length; i++) {
			HotkeyRule r = rules.get(i);
			if (r.key == HotkeyRule.NO_KEY || !r.enabled) {
				wasDown[i] = true;
				continue;
			}
			boolean can = free || (menu && r.worksInMenus());
			boolean down = can && InputConstants.isKeyDown(mc.getWindow(), r.key);
			if (down && !wasDown[i]) {
				press(mc, r);
			}
			wasDown[i] = down;
		}
	}

	/** Which block of {@code r} would run right now (see {@link HotkeyRule#pickIndex}), as if no menu were open. */
	public int preview(Minecraft mc, HotkeyRule r) {
		facts.mc = mc;
		facts.ignoreMenu = true;
		try {
			return r.pickIndex(facts);
		} finally {
			facts.ignoreMenu = false;
		}
	}

	/** Runs the rule's matching block. Returns what happened (for the editor and the smoke test). */
	public String press(Minecraft mc, HotkeyRule r) {
		facts.mc = mc;
		HotkeyRule.Action a = r.pick(facts);
		if (a == null || !a.doesSomething()) {
			return lastResult = r.name + ": no block fits right now";
		}
		long now = System.currentTimeMillis();
		if (now - lastRun < MIN_GAP_MS) {
			return lastResult = r.name + ": too fast (one action per half second)";
		}
		lastRun = now;
		String done = run(mc, a);
		lastResult = r.name + ": " + done;
		if (feedback.get() && mc.player != null) {
			mc.player.sendOverlayMessage(Component.literal("§d" + r.name + " §7→ §f" + done));
		}
		return lastResult;
	}

	private String run(Minecraft mc, HotkeyRule.Action a) {
		if (mc.player == null) {
			return "not in a world";
		}
		switch (a.type) {
			case COMMAND -> {
				mc.player.connection.sendCommand(a.command());
				return a.describe();
			}
			case CHAT -> {
				mc.player.connection.sendChat(a.value.trim());
				return a.describe();
			}
			case TOGGLE -> {
				Module m = findModule(a.value);
				if (m == null || m == this) {
					return "no feature called \"" + a.value.trim() + "\"";
				}
				m.toggle();
				return m.name + (m.isEnabled() ? " on" : " off");
			}
			default -> {
				return "nothing";
			}
		}
	}

	/** A feature by id or by its menu name (case-free). */
	public static Module findModule(String nameOrId) {
		String want = nameOrId == null ? "" : nameOrId.trim();
		Module m = ModuleManager.byId(want);
		if (m != null) {
			return m;
		}
		for (Module x : ModuleManager.all()) {
			if (x.name.equalsIgnoreCase(want)) {
				return x;
			}
		}
		return null;
	}

	public HotkeyRule addRule() {
		if (rules.size() >= MAX_RULES) {
			return null;
		}
		HotkeyRule r = HotkeyRule.starter("Hotkey " + (rules.size() + 1));
		rules.add(r);
		changed();
		return r;
	}

	// ---- saving ----

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		for (HotkeyRule r : rules) {
			a.add(r.toJson());
		}
		out.add("rules", a);
	}

	@Override
	public void loadData(JsonObject in) {
		rules.clear();
		if (in.has("rules") && in.get("rules").isJsonArray()) {
			for (JsonElement e : in.getAsJsonArray("rules")) {
				if (rules.size() < MAX_RULES) {
					rules.add(HotkeyRule.fromJson(e));
				}
			}
		}
		wasDown = new boolean[rules.size()];
		java.util.Arrays.fill(wasDown, true);
	}

	/** Reads the live game only when a key is pressed (never every tick). */
	private static final class LiveFacts implements HotkeyFacts {
		Minecraft mc;
		boolean ignoreMenu;

		@Override
		public boolean onSkyblock() {
			return SkyblockContext.onSkyblock();
		}

		@Override
		public String island() {
			String s = SkyblockContext.islandName();
			return s == null ? "" : s;
		}

		@Override
		public String area() {
			String s = SkyblockContext.zone();
			return s == null ? "" : s;
		}

		@Override
		public String held() {
			if (mc.player == null) {
				return "";
			}
			ItemStack stack = mc.player.getMainHandItem();
			if (stack.isEmpty()) {
				return "";
			}
			String name = stack.getHoverName().getString();
			try {
				PriceKeys k = ItemKeyReader.read(stack);
				if (k != null && k.id() != null) {
					return name + " " + k.id();
				}
			} catch (RuntimeException ignored) {
				// odd item data: the name is enough
			}
			return name;
		}

		@Override
		public boolean keyDown(int key) {
			return key >= 0 && InputConstants.isKeyDown(mc.getWindow(), key);
		}

		@Override
		public boolean sneaking() {
			return mc.player != null && mc.player.isShiftKeyDown();
		}

		@Override
		public boolean inParty() {
			return ModuleManager.byId("party") instanceof PartyModule pm && pm.isEnabled() && pm.party().inParty();
		}

		@Override
		public boolean slayerActive() {
			String s = SkyblockContext.slayerBoss();
			return s != null && !s.isEmpty();
		}

		@Override
		public float healthPercent() {
			if (mc.player == null || mc.player.getMaxHealth() <= 0) {
				return 100;
			}
			return mc.player.getHealth() * 100f / mc.player.getMaxHealth();
		}

		@Override
		public String menuTitle() {
			Screen s = mc.gui.screen();
			return !ignoreMenu && s instanceof AbstractContainerScreen<?> ? s.getTitle().getString() : null;
		}

		@Override
		public boolean sidebarHas(String lower) {
			for (int i = 0; i < SkyblockContext.sidebarCount(); i++) {
				String l = SkyblockContext.sidebarLine(i);
				if (l != null && l.toLowerCase(Locale.ROOT).contains(lower)) {
					return true;
				}
			}
			return false;
		}

		@Override
		public boolean tabHas(String lower) {
			for (int i = 0; i < SkyblockContext.tabCount(); i++) {
				String l = SkyblockContext.tabLine(i);
				if (l != null && l.toLowerCase(Locale.ROOT).contains(lower)) {
					return true;
				}
			}
			return false;
		}
	}
}
