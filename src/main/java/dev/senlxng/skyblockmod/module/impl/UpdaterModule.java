package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ButtonSetting;
import dev.senlxng.skyblockmod.update.Updater;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Updater (0.5.20): updates Polychrome from this Mac's build folder without reinstalling. When you
 * join a world it says so if a newer build is there ([Update] in chat); the menu button and
 * {@code /polychrome update} do the same. The new version is used after you restart the game.
 */
public final class UpdaterModule extends Module implements TickListener {
	private final BooleanSetting tell = add(new BooleanSetting(
			"tell", "Tell me on join", "When you join a world, say in chat if a newer Polychrome is ready", true));
	@SuppressWarnings("unused")
	private final ButtonSetting button = add(new ButtonSetting(
			"update", "Update now", "Takes the newest Polychrome build; it's used after you restart the game",
			"Update", () -> update(this::say)));

	private boolean told;
	private volatile Updater.Result pendingTell;

	public UpdaterModule() {
		super("updater", "Updater", "Update Polychrome from inside the game: newest build, used after a restart",
				Category.GENERAL);
		String done = Updater.finishLeftover();
		if (done != null) {
			pendingTell = new Updater.Result(Updater.Status.STAGED, Updater.currentVersion(), done, null);
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		Updater.Result r = pendingTell;
		if (r != null) {
			pendingTell = null;
			if (r.status() == Updater.Status.STAGED) {
				say(Component.literal("Polychrome " + r.newest() + " is installed: restart the game to use it.")
						.withStyle(ChatFormatting.GREEN));
			} else if (r.status() == Updater.Status.NEWER) {
				say(Component.literal("Polychrome " + r.newest() + " is ready (you have " + r.current() + ").  ")
						.withStyle(ChatFormatting.LIGHT_PURPLE)
						.append(Component.literal("[Update]").withStyle(s -> s.withColor(ChatFormatting.YELLOW)
								.withClickEvent(new ClickEvent.RunCommand("/polychrome update"))
								.withHoverEvent(new HoverEvent.ShowText(Component.literal("Use it from the next start"))))));
			}
		}
		if (!told && tell.get()) {
			told = true;
			CompletableFuture.supplyAsync(Updater::check).thenAccept(res -> {
				if (res.status() == Updater.Status.NEWER) {
					pendingTell = res;
				}
			});
		}
	}

	/** The Update button / command: check, then copy the newest build in. Replies through {@code out}. */
	public void update(Consumer<Component> out) {
		CompletableFuture.supplyAsync(() -> {
			Updater.Result r = Updater.check();
			if (r.status() != Updater.Status.NEWER) {
				return r;
			}
			String error = Updater.stage(r.jar(), r.newest());
			return error == null ? new Updater.Result(Updater.Status.STAGED, r.current(), r.newest(), null)
					: new Updater.Result(Updater.Status.NO_FOLDER, r.current(), "error: " + error, null);
		}).thenAccept(r -> Minecraft.getInstance().execute(() -> out.accept(message(r))));
	}

	static Component message(Updater.Result r) {
		return switch (r.status()) {
			case STAGED -> Component.literal("Polychrome " + r.newest() + " is installed. Quit the game and press Play to use it.")
					.withStyle(ChatFormatting.GREEN);
			case UP_TO_DATE -> Component.literal("Polychrome is up to date (" + r.current() + ").").withStyle(ChatFormatting.GREEN);
			case DEV -> Component.literal("Newest build is " + r.newest() + ", but this game runs Polychrome from the development setup.")
					.withStyle(ChatFormatting.GRAY);
			case NO_FOLDER -> Component.literal(r.newest() != null && r.newest().startsWith("error: ")
					? "Update failed: " + r.newest().substring(7)
					: "No builds found in " + Updater.buildFolder()).withStyle(ChatFormatting.RED);
			case NEWER -> Component.literal("Polychrome " + r.newest() + " is ready.").withStyle(ChatFormatting.LIGHT_PURPLE);
		};
	}

	private void say(Component body) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE).append(body));
		}
	}
}
