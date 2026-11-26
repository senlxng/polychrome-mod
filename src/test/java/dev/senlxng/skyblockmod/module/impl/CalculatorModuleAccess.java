package dev.senlxng.skyblockmod.module.impl;

/** Test access to CalculatorModule's package-private "=" helper (pure; doesn't load the game). */
public final class CalculatorModuleAccess {
	private CalculatorModuleAccess() {
	}

	public static String answer(String text) {
		return CalculatorModule.answerForEquals(text);
	}
}
