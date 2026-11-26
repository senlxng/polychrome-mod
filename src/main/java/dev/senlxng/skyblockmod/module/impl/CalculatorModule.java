package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.ui.Calc;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.List;

/**
 * Calculator in every search box: type a sum ("64*5", "1.5m/3", "(12k+800)*2") in any text box
 * (the item list, the menu search, storage search, Hypixel's bazaar / auction search and amount
 * signs...) and "= 320" shows under it. End it with "=" and the answer replaces the sum. Chat is
 * left alone. Only reads and changes what you typed; nothing is sent.
 */
public final class CalculatorModule extends Module implements ScreenListener {
	private static final VarHandle SIGN_MESSAGES = signField("messages", String[].class);
	private static final VarHandle SIGN_LINE = signField("line", int.class);
	private static final VarHandle SIGN_FIELD = signField("signField", TextFieldHelper.class);

	private final BooleanSetting signs = add(new BooleanSetting(
			"signs", "Sign inputs too", "Also on signs Hypixel asks you to type in (bazaar amounts, auction search)", true));
	private final BooleanSetting equalsKey = add(new BooleanSetting(
			"equals", "\"=\" puts the answer in", "End a sum with = and the box gets the answer instead", true));

	private String lastText = "";
	private String lastAnswer = "";

	public CalculatorModule() {
		super("calculator", "Calculator", "Type a sum in any search box (64*5, 1.5m/3) to see the answer; end with = to use it",
				Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	private static VarHandle signField(String name, Class<?> type) {
		try {
			return MethodHandles.privateLookupIn(AbstractSignEditScreen.class, MethodHandles.lookup())
					.findVarHandle(AbstractSignEditScreen.class, name, type);
		} catch (ReflectiveOperationException | RuntimeException e) {
			Polychrome.LOGGER.warn("Calculator: can't read signs ({})", name);
			return null;
		}
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (screen instanceof ChatScreen) {
			return;
		}
		ScreenEvents.afterTick(screen).register(this::tick);
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> draw(s, g, mc.font));
	}

	/** The focused text box of a screen, or null. */
	private static EditBox focusedBox(Screen s) {
		List<AbstractWidget> widgets = Screens.getWidgets(s);
		for (int k = 0; k < widgets.size(); k++) {
			if (widgets.get(k) instanceof EditBox e && e.isFocused() && e.isVisible()) {
				return e;
			}
		}
		return null;
	}

	private void tick(Screen s) {
		if (!isEnabled() || !equalsKey.get()) {
			return;
		}
		EditBox box = focusedBox(s);
		if (box != null) {
			String v = box.getValue();
			String answer = answerForEquals(v);
			if (answer != null) {
				box.setValue(answer);
				box.moveCursorToEnd(false);
			}
			return;
		}
		if (signs.get() && s instanceof AbstractSignEditScreen sign && SIGN_MESSAGES != null && SIGN_LINE != null) {
			String[] lines = (String[]) SIGN_MESSAGES.get(sign);
			int line = (int) SIGN_LINE.get(sign);
			if (line >= 0 && line < lines.length) {
				String answer = answerForEquals(lines[line]);
				if (answer != null) {
					lines[line] = answer;
					if (SIGN_FIELD != null && SIGN_FIELD.get(sign) instanceof TextFieldHelper f) {
						f.setCursorToEnd();
					}
				}
			}
		}
	}

	/** "64*5=" -> "320"; null if the text doesn't end with "=" after a sum. */
	static String answerForEquals(String v) {
		if (v == null || !v.endsWith("=") || v.length() < 2) {
			return null;
		}
		String sum = v.substring(0, v.length() - 1);
		double r = Calc.eval(sum);
		return Double.isNaN(r) ? null : Calc.plain(r);
	}

	private void draw(Screen s, GuiGraphicsExtractor g, Font font) {
		if (!isEnabled()) {
			return;
		}
		EditBox box = focusedBox(s);
		if (box != null) {
			String answer = answer(box.getValue());
			if (answer != null) {
				int x = box.getX();
				int y = box.getY() + box.getHeight() + 2;
				tag(g, font, answer, x, y);
			}
			return;
		}
		if (signs.get() && s instanceof AbstractSignEditScreen sign && SIGN_MESSAGES != null && SIGN_LINE != null) {
			String[] lines = (String[]) SIGN_MESSAGES.get(sign);
			int line = (int) SIGN_LINE.get(sign);
			if (line >= 0 && line < lines.length) {
				String answer = answer(lines[line]);
				if (answer != null) {
					tag(g, font, answer, s.width / 2 - font.width(answer) / 2 - 3, 54);
				}
			}
		}
	}

	/** "= 320" for a sum (cached for the same text), else null. */
	private String answer(String text) {
		if (text == null) {
			return null;
		}
		if (!text.equals(lastText)) {
			lastText = text;
			lastAnswer = Calc.isSum(text) ? "= " + Calc.format(Calc.eval(text)) : null;
		}
		return lastAnswer;
	}

	private static void tag(GuiGraphicsExtractor g, Font font, String text, int x, int y) {
		int w = font.width(text) + 6;
		g.fill(x, y, x + w, y + 12, 0xE0000000);
		g.fill(x, y, x + 1, y + 12, Theme.ACCENT);
		g.text(font, text, x + 4, y + 2, 0xFFFFE070, false);
	}
}
