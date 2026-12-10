package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.Polychrome;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/**
 * Reads a container screen's protected fields (position, size, hovered slot). 26.x keeps
 * Mojang's names at runtime, so VarHandles read them directly (no mixin needed). If a field
 * can't be found, a sensible guess is returned instead.
 */
public final class ContainerAccess {
	private static final VarHandle LEFT_POS = find("leftPos", int.class);
	private static final VarHandle TOP_POS = find("topPos", int.class);
	private static final VarHandle IMAGE_WIDTH = find("imageWidth", int.class);
	private static final VarHandle IMAGE_HEIGHT = find("imageHeight", int.class);
	private static final VarHandle HOVERED = find("hoveredSlot", Slot.class);

	private ContainerAccess() {
	}

	private static VarHandle find(String name, Class<?> type) {
		try {
			MethodHandles.Lookup l = MethodHandles.privateLookupIn(AbstractContainerScreen.class, MethodHandles.lookup());
			return l.findVarHandle(AbstractContainerScreen.class, name, type);
		} catch (ReflectiveOperationException | RuntimeException e) {
			Polychrome.LOGGER.warn("Can't read container field {}; guessing it instead", name, e);
			return null;
		}
	}

	public static int imageWidth(AbstractContainerScreen<?> s) {
		return IMAGE_WIDTH != null ? (int) IMAGE_WIDTH.get(s) : 176;
	}

	public static int imageHeight(AbstractContainerScreen<?> s) {
		return IMAGE_HEIGHT != null ? (int) IMAGE_HEIGHT.get(s) : 166;
	}

	public static int leftPos(AbstractContainerScreen<?> s) {
		return LEFT_POS != null ? (int) LEFT_POS.get(s) : (s.width - imageWidth(s)) / 2;
	}

	public static int topPos(AbstractContainerScreen<?> s) {
		return TOP_POS != null ? (int) TOP_POS.get(s) : (s.height - imageHeight(s)) / 2;
	}

	/** Moves the whole menu (the big storage view puts it at 0, 0 so slot positions are screen positions). */
	public static void setPos(AbstractContainerScreen<?> s, int left, int top) {
		if (LEFT_POS != null && TOP_POS != null) {
			LEFT_POS.set(s, left);
			TOP_POS.set(s, top);
		}
	}

	/** The slot under the mouse (updated while the screen draws), or null. */
	public static Slot hoveredSlot(AbstractContainerScreen<?> s) {
		return HOVERED != null ? (Slot) HOVERED.get(s) : null;
	}

	/** Smoke test: pretend the mouse is over this slot. */
	public static void setHoveredSlotForTest(AbstractContainerScreen<?> s, Slot slot) {
		if (HOVERED != null) {
			HOVERED.set(s, slot);
		}
	}
}
