package dev.senlxng.skyblockmod.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** One way to tell the player something: a chat line, and optionally a big title and a ping. */
public final class Alerts {
	/** Last alert text (smoke test). */
	public static String last = "";
	private static final java.util.ArrayDeque<String> RECENT = new java.util.ArrayDeque<>();

	/** The last few alert texts, oldest first (smoke test, debugging). */
	public static java.util.List<String> recent() {
		return new java.util.ArrayList<>(RECENT);
	}

	private Alerts() {
	}

	/** "[Polychrome] text" in chat. */
	public static void chat(String text, ChatFormatting color) {
		chat(text, color, null, null);
	}

	/** "[Polychrome] text" in chat; clicking it runs {@code clickCommand} (null = not clickable). */
	public static void chat(String text, ChatFormatting color, String clickCommand, String hover) {
		Minecraft mc = Minecraft.getInstance();
		last = text;
		if (RECENT.size() >= 8) {
			RECENT.removeFirst();
		}
		RECENT.addLast(text);
		if (mc.player != null) {
			var body = Component.literal(text).withStyle(color);
			if (clickCommand != null) {
				body = body.withStyle(s -> s.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand(clickCommand))
						.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal(hover == null ? clickCommand : hover)))
						.withUnderlined(true));
			}
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE).append(body));
		}
	}

	/** Only a title (and optionally a ping), no chat line: for things that happen often, like a fish biting. */
	public static void titleOnly(String text, ChatFormatting color, boolean sound) {
		last = text;
		if (RECENT.size() >= 8) {
			RECENT.removeFirst();
		}
		RECENT.addLast(text);
		Minecraft mc = Minecraft.getInstance();
		mc.gui.hud.setTimes(2, 20, 5);
		mc.gui.hud.setTitle(Component.literal(""));
		mc.gui.hud.setSubtitle(Component.literal(text).withStyle(color));
		if (sound && mc.player != null) {
			mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.5f);
		}
	}

	/** Chat line plus, if {@code title}, a title in the middle of the screen and a short ping. */
	public static void alert(String text, ChatFormatting color, boolean title, boolean sound) {
		alert(text, color, title, sound, null, null);
	}

	/** Like {@link #alert(String, ChatFormatting, boolean, boolean)}, with a clickable chat line. */
	public static void alert(String text, ChatFormatting color, boolean title, boolean sound, String clickCommand, String hover) {
		chat(text, color, clickCommand, hover);
		Minecraft mc = Minecraft.getInstance();
		if (title) {
			mc.gui.hud.setTimes(5, 40, 10);
			mc.gui.hud.setTitle(Component.literal(""));
			mc.gui.hud.setSubtitle(Component.literal(text).withStyle(color));
		}
		if (sound && mc.player != null) {
			mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.5f);
		}
	}
}
