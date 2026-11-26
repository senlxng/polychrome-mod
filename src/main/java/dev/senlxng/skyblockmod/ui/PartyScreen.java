package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.module.impl.PartyModule;
import dev.senlxng.skyblockmod.party.Party;
import dev.senlxng.skyblockmod.party.PartyActions;
import dev.senlxng.skyblockmod.party.PartyActions.Action;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Party Menu: members (leader crown, online dot), and one-click party commands. Each button
 * sends exactly one {@code /p ...} command through {@link PartyModule#send}; transfer, kick,
 * leave and disband ask for a second click first ("Sure?"). Rebuilt only when the party changes.
 */
public final class PartyScreen extends Screen {
	private static final int ROW = 20;
	private static final int HEADER = 30;
	private static final int FOOTER = 52;
	private static final int PAD = 6;
	private static final long ARM_MS = 3000;
	private static final int GOLD = 0xFFFFD45A;
	private static final int ONLINE = 0xFF55FF55;
	private static final int OFFLINE = 0xFFFF5555;

	private final PartyModule module;
	private final Party party;
	/** Button label -> what it does (also used by the smoke test). */
	private final Map<String, Runnable> actions = new HashMap<>();
	private EditBox invite;
	private String inviteText = "";
	private boolean inviteFocused;
	private int seenVersion = -1;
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

	public PartyScreen(PartyModule module) {
		super(Component.literal("Party"));
		this.module = module;
		this.party = module.party();
	}

	private String me() {
		return PartyModule.myName(minecraft);
	}

	/** Leader-only buttons show when you lead, or when who leads isn't known yet. */
	private boolean mayLead() {
		String leader = party.leader();
		return leader == null || leader.equalsIgnoreCase(me());
	}

	@Override
	protected void init() {
		actions.clear();
		seenVersion = party.version();
		List<Party.Member> ms = party.members();
		pw = Math.min(width - 16, 300);
		int maxRows = Math.max(1, (height - 24 - HEADER - FOOTER) / ROW);
		visibleRows = Math.max(1, Math.min(ms.size(), maxRows));
		first = Math.max(0, Math.min(first, ms.size() - visibleRows));
		ph = HEADER + visibleRows * ROW + FOOTER;
		px = (width - pw) / 2;
		py = (height - ph) / 2;

		boolean lead = mayLead();
		int rowY = py + HEADER;
		for (int i = first; i < Math.min(ms.size(), first + visibleRows); i++) {
			Party.Member m = ms.get(i);
			if (!lead || m.name().equalsIgnoreCase(me())) {
				rowY += ROW;
				continue;
			}
			int bx = px + pw - PAD;
			bx = rowButton(Action.KICK, "Kick", m.name(), bx, rowY, 34);
			bx = rowButton(Action.TRANSFER, "Transfer", m.name(), bx, rowY, 52);
			if (m.role() != Party.Role.MODERATOR) {
				rowButton(Action.PROMOTE, "Promote", m.name(), bx, rowY, 50);
			}
			rowY += ROW;
		}

		int fy = py + ph - FOOTER + 6;
		invite = new EditBox(font, px + PAD, fy, pw - PAD * 3 - 50, 16, Component.literal("Player name"));
		invite.setHint(Component.literal("Player name to invite"));
		invite.setMaxLength(16);
		invite.setValue(inviteText);
		invite.setResponder(t -> inviteText = t);
		addRenderableWidget(invite);
		if (inviteFocused) {
			setInitialFocus(invite);
		}
		button(Action.INVITE, "Invite", null, px + pw - PAD - 50, fy, 50, () -> inviteText);

		int by = fy + 22;
		int n = 2 + (party.inParty() ? 1 : 0) + (party.inParty() && lead ? 1 : 0);
		int bw = (pw - PAD * 2 - (n - 1) * 4) / n;
		int bx = px + PAD;
		button(Action.LIST, "Refresh list", null, bx, by, bw, null);
		bx += bw + 4;
		button(Action.WARP, "Warp party", null, bx, by, bw, null);
		bx += bw + 4;
		if (party.inParty()) {
			button(Action.LEAVE, "Leave", null, bx, by, bw, null);
			bx += bw + 4;
			if (lead) {
				button(Action.DISBAND, "Disband", null, bx, by, bw, null);
			}
		}
	}

	/** A small button on a member's row, right-aligned; returns the x left of it. */
	private int rowButton(Action a, String label, String name, int right, int y, int w) {
		button(a, label, name, right - w, y + 2, w, null);
		return right - w - 3;
	}

	private void button(Action a, String label, String name, int x, int y, int w, java.util.function.Supplier<String> nameFrom) {
		String key = name == null ? label : label + " " + name;
		boolean isArmed = key.equals(armed) && System.currentTimeMillis() - armedAt < ARM_MS;
		Runnable run = () -> click(a, key, name != null ? name : nameFrom != null ? nameFrom.get() : null);
		actions.put(key, run);
		Button b = Button.builder(Component.literal(isArmed ? "Sure?" : label), x2 -> run.run())
				.bounds(x, y, w, 16).build();
		addRenderableWidget(b);
	}

	private void click(Action a, String key, String name) {
		long now = System.currentTimeMillis();
		if (a.risky() && module.confirmRisky() && !(key.equals(armed) && now - armedAt < ARM_MS)) {
			armed = key;
			armedAt = now;
			keepInvite();
			rebuildWidgets();
			return;
		}
		armed = null;
		String sent = module.send(a, name);
		if (sent != null) {
			say("Sent /" + sent);
			if (a == Action.INVITE) {
				inviteText = "";
			}
		} else if (a.needsName && !PartyActions.validName(name == null ? "" : name.trim())) {
			say(a == Action.INVITE ? "Type a player name first" : "Not a valid name");
		}
		keepInvite();
		rebuildWidgets();
	}

	private void keepInvite() {
		if (invite != null) {
			inviteFocused = invite.isFocused();
		}
	}

	private void say(String text) {
		note = text;
		noteAt = System.currentTimeMillis();
	}

	@Override
	public void tick() {
		boolean armExpired = armed != null && System.currentTimeMillis() - armedAt >= ARM_MS;
		if (party.version() != seenVersion || armExpired) {
			if (armExpired) {
				armed = null;
			}
			keepInvite();
			rebuildWidgets();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, width, height, 0x90000000);
		// Panel with a soft sheen across the top (the clean, slightly glossy look)
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.fillGradient(px + 1, py + 1, px + pw - 1, py + HEADER - 4, 0x22FFFFFF, 0x00FFFFFF);
		g.outline(px, py, pw, ph, Theme.BORDER);
		g.fill(px + PAD, py + 7, px + PAD + 2, py + 25, Theme.ACCENT);
		g.text(font, "Party", px + PAD + 6, py + 7, Theme.TEXT, true);
		g.text(font, status(), px + PAD + 6, py + 17, Theme.TEXT_DIM, true);
		if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3000) {
			g.text(font, note, px + pw - PAD - font.width(note), py + 7, Theme.ACCENT, true);
		}
		g.fill(px + 1, py + HEADER - 2, px + pw - 1, py + HEADER - 1, Theme.SEPARATOR);

		List<Party.Member> ms = party.members();
		int y = py + HEADER;
		if (ms.isEmpty()) {
			g.centeredText(font, "Not in a party (or not known yet)", px + pw / 2, y + 6, Theme.TEXT_DIM);
		}
		String me = me();
		for (int i = first; i < Math.min(ms.size(), first + visibleRows); i++) {
			Party.Member m = ms.get(i);
			boolean hover = mx >= px + 2 && mx < px + pw - 2 && my >= y && my < y + ROW;
			g.fill(px + 2, y + 1, px + pw - 2, y + ROW - 1, hover ? Theme.CARD_HOVER : Theme.CARD);
			int dot = switch (m.online()) {
				case ONLINE -> ONLINE;
				case OFFLINE -> OFFLINE;
				default -> Theme.TEXT_DISABLED;
			};
			g.text(font, "●", px + PAD + 2, y + 6, dot, true);
			int nx = px + PAD + 12;
			if (m.role() == Party.Role.LEADER) {
				g.text(font, "♔", nx, y + 6, GOLD, true);
				nx += font.width("♔") + 3;
			} else if (m.role() == Party.Role.MODERATOR) {
				g.text(font, "◆", nx, y + 6, Theme.ACCENT, true);
				nx += font.width("◆") + 3;
			}
			boolean self = m.name().equalsIgnoreCase(me);
			g.text(font, m.name(), nx, y + 6, m.online() == Party.Online.OFFLINE ? Theme.TEXT_DIM : Theme.TEXT, true);
			if (self) {
				g.text(font, "you", nx + font.width(m.name()) + 4, y + 6, Theme.TEXT_DISABLED, true);
			}
			y += ROW;
		}
		if (ms.size() > visibleRows) {
			String more = (first + 1) + "–" + Math.min(ms.size(), first + visibleRows) + " of " + ms.size() + " · scroll";
			g.text(font, more, px + pw - PAD - font.width(more), py + 17, Theme.TEXT_DISABLED, true);
		}
		super.extractRenderState(g, mx, my, pt);
	}

	private String status() {
		if (!party.inParty()) {
			return "Not in a party · Refresh list to check";
		}
		String leader = party.leader();
		String count = party.size() + (party.size() == 1 ? " member" : " members");
		if (leader == null) {
			return count + " · leader unknown, Refresh list";
		}
		return count + (leader.equalsIgnoreCase(me()) ? " · you lead" : " · led by " + leader);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		int max = Math.max(0, party.size() - visibleRows);
		int next = Math.max(0, Math.min(max, first - (int) Math.signum(sy)));
		if (next != first) {
			first = next;
			keepInvite();
			rebuildWidgets();
		}
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Presses the button with this label ("Warp party", "Kick Bob"); false if there's none (smoke test). */
	public boolean pressForTest(String label) {
		Runnable r = actions.get(label);
		if (r == null) {
			return false;
		}
		r.run();
		return true;
	}

	public String statusForTest() {
		return status();
	}
}
