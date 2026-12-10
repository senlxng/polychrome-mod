package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.chat.ChatCopy;
import dev.senlxng.skyblockmod.chat.ChatHide;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ChatFilterListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * Chat Buttons (id chat_copy): small buttons beside every chat message; open chat (T) to click
 * them. ⧉ (0.5.18) copies the message's text (plain, no colour codes). ✖ (0.5.19) hides this
 * message and every one like it from now on (only numbers may differ): it runs
 * {@code /polychrome filter hide <id>}, which adds a rule to the Chat module's own filters
 * ({@code /polychrome filter undo} takes it back). Only changes how lines are shown, on your side:
 * trackers still read the original message first.
 */
public final class ChatCopyModule extends Module implements ChatFilterListener {
	private static final Component HOVER = Component.literal("Click to copy this message").withStyle(ChatFormatting.GRAY);
	private static final Component HIDE_HOVER = Component.literal("Hide this message and all like it from now on\n")
			.withStyle(ChatFormatting.GRAY)
			.append(Component.literal("Undo: /polychrome filter undo").withStyle(ChatFormatting.DARK_GRAY));

	private final BooleanSetting copy = add(new BooleanSetting(
			"copy", "Copy button", "⧉ beside each message copies its text", true));
	private final BooleanSetting hide = add(new BooleanSetting(
			"hide", "Hide button", "✖ beside each message hides it and every message like it from now on", true));

	private final ChoiceSetting where = add(new ChoiceSetting(
			"where", "Button side", "Where the copy button goes on each message", 0, "Right", "Left"));

	public ChatCopyModule() {
		super("chat_copy", "Chat Buttons", "Buttons beside chat messages: ⧉ copies the text, ✖ hides messages like it",
				Category.GENERAL);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public boolean hideMessage(Component message, boolean actionBar) {
		return false;
	}

	@Override
	public Component formatMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return message;
		}
		String text = ChatCopy.copyText(message.getString());
		if (!ChatCopy.worthCopying(text)) {
			return message;
		}
		boolean left = where.index() == 1;
		MutableComponent buttons = Component.empty();
		if (copy.get()) {
			buttons.append(Component.literal("⧉").withStyle(s -> s
					.withColor(ChatFormatting.DARK_GRAY)
					.withClickEvent(new ClickEvent.CopyToClipboard(text))
					.withHoverEvent(new HoverEvent.ShowText(HOVER))));
		}
		if (hide.get() && ModuleManager.byId("chat") instanceof ChatModule chat) {
			String line = TextUtil.clean(message.getString()).trim(); // the line the filters match
			int id = chat.buttons().offer(ChatHide.likeRule(line), line);
			if (copy.get()) {
				buttons.append(" ");
			}
			buttons.append(Component.literal("✖").withStyle(s -> s
					.withColor(ChatFormatting.DARK_GRAY)
					.withClickEvent(new ClickEvent.RunCommand("/polychrome filter hide " + id))
					.withHoverEvent(new HoverEvent.ShowText(HIDE_HOVER))));
		}
		if (buttons.getSiblings().isEmpty()) {
			return message;
		}
		return left ? Component.empty().append(buttons).append(" ").append(message)
				: message.copy().append(" ").append(buttons);
	}
}
