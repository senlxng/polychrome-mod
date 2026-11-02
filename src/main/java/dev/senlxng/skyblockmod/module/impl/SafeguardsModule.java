package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Stops clicks that lose you something by accident. It only ever <i>blocks</i> a click you
 * make; it never clicks for you. Hold the bypass key (Left Alt) to do it anyway.
 *
 * <ul>
 *   <li><b>Inferno Minion Fuel</b>: taking it out of a minion (or picking the minion up while
 *       it's inside) destroys it. In a minion menu, clicks and hotkeys on the fuel and on
 *       "Pickup Minion" are blocked while that fuel is in.</li>
 * </ul>
 */
public final class SafeguardsModule extends Module implements ScreenListener {
	private static final String INFERNO = "Inferno Minion Fuel";

	private final BooleanSetting infernoFuel = add(new BooleanSetting(
			"inferno_fuel", "Protect Inferno fuel", "Block taking out Inferno Minion Fuel or picking up a minion that has it", true));
	private final KeySetting bypass = add(new KeySetting(
			"bypass", "Allow anyway key", "Hold this key to let a blocked click through", InputConstants.KEY_LALT));

	private long lastNotice;
	private int blockedCount;

	public SafeguardsModule() {
		super("safeguards", "Safeguards", "Blocks clicks that would destroy Inferno Minion Fuel (hold Alt to allow)",
				Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (!(screen instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !blocks(cs, ContainerAccess.hoveredSlot(cs), true));
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> !(isSlotKey(mc, e)
				&& blocks(cs, ContainerAccess.hoveredSlot(cs), true)));
	}

	/** Keys that move the hovered item: drop, hotbar 1-9, swap to offhand. */
	private static boolean isSlotKey(Minecraft mc, KeyEvent e) {
		if (mc.options.keyDrop.matches(e) || mc.options.keySwapOffhand.matches(e)) {
			return true;
		}
		for (KeyMapping k : mc.options.keyHotbarSlots) {
			if (k.matches(e)) {
				return true;
			}
		}
		return false;
	}

	/** True if acting on {@code slot} in this screen should be stopped. */
	public boolean blocks(AbstractContainerScreen<?> screen, Slot slot, boolean notify) {
		if (!isEnabled() || !infernoFuel.get() || slot == null || slot.container instanceof Inventory) {
			return false;
		}
		String title = TextUtil.clean(screen.getTitle().getString());
		if (!title.contains("Minion")) {
			return false;
		}
		String name = itemName(slot.getItem());
		boolean danger = name.contains(INFERNO) || (name.equals("Pickup Minion") && hasInfernoFuel(screen));
		if (!danger || bypassHeld()) {
			return false;
		}
		blockedCount++;
		if (notify) {
			tell(name.contains(INFERNO) ? "Taking out Inferno Minion Fuel destroys it."
					: "This minion has Inferno Minion Fuel; picking it up destroys the fuel.");
		}
		return true;
	}

	private static boolean hasInfernoFuel(AbstractContainerScreen<?> screen) {
		for (Slot s : screen.getMenu().slots) {
			if (!(s.container instanceof Inventory) && itemName(s.getItem()).contains(INFERNO)) {
				return true;
			}
		}
		return false;
	}

	private static String itemName(ItemStack stack) {
		return stack.isEmpty() ? "" : TextUtil.clean(stack.getHoverName().getString());
	}

	private boolean bypassHeld() {
		Minecraft mc = Minecraft.getInstance();
		return bypass.isBound() && InputConstants.isKeyDown(mc.getWindow(), bypass.get());
	}

	private void tell(String why) {
		long now = System.currentTimeMillis();
		Minecraft mc = Minecraft.getInstance();
		if (now - lastNotice < 2000 || mc.player == null) {
			return;
		}
		lastNotice = now;
		String key = bypass.isBound() ? InputConstants.Type.KEYSYM.getOrCreate(bypass.get()).getDisplayName().getString() : null;
		mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal("Blocked: " + why + (key != null ? " Hold " + key + " to do it anyway." : ""))
						.withStyle(ChatFormatting.RED)));
	}

	/** How many clicks were blocked this session (smoke test). */
	public int blockedCount() {
		return blockedCount;
	}
}
