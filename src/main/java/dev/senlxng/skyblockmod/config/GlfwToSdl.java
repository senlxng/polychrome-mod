package dev.senlxng.skyblockmod.config;

/**
 * Minecraft 26.3 moved from GLFW to SDL: key numbers are now SDL scancodes (the USB keyboard
 * codes), so a key saved by 26.2 (GLFW 79 = O) means something else in 26.3 (79 = Right arrow).
 * This turns an old GLFW key code into the new number. Pure: no Minecraft classes.
 */
public final class GlfwToSdl {
	private GlfwToSdl() {
	}

	/** The SDL scancode for this GLFW key code; -1 stays -1 (unbound), unknown codes give -1. */
	public static int key(int glfw) {
		if (glfw >= 65 && glfw <= 90) {
			return glfw - 65 + 4; // A..Z
		}
		if (glfw >= 49 && glfw <= 57) {
			return glfw - 49 + 30; // 1..9
		}
		if (glfw >= 290 && glfw <= 301) {
			return glfw - 290 + 58; // F1..F12
		}
		if (glfw >= 302 && glfw <= 313) {
			return glfw - 302 + 104; // F13..F24
		}
		if (glfw >= 321 && glfw <= 329) {
			return glfw - 321 + 89; // numpad 1..9
		}
		return switch (glfw) {
			case 48 -> 39; // 0
			case 32 -> 44; // space
			case 39 -> 52; // '
			case 44 -> 54; // ,
			case 45 -> 45; // -
			case 46 -> 55; // .
			case 47 -> 56; // /
			case 59 -> 51; // ;
			case 61 -> 46; // =
			case 91 -> 47; // [
			case 92 -> 49; // backslash
			case 93 -> 48; // ]
			case 96 -> 53; // `
			case 161, 162 -> 100; // non-US keys
			case 256 -> 41; // escape
			case 257 -> 40; // enter
			case 258 -> 43; // tab
			case 259 -> 42; // backspace
			case 260 -> 73; // insert
			case 261 -> 76; // delete
			case 262 -> 79; // right
			case 263 -> 80; // left
			case 264 -> 81; // down
			case 265 -> 82; // up
			case 266 -> 75; // page up
			case 267 -> 78; // page down
			case 268 -> 74; // home
			case 269 -> 77; // end
			case 280 -> 57; // caps lock
			case 281 -> 71; // scroll lock
			case 282 -> 83; // num lock
			case 283 -> 70; // print screen
			case 284 -> 72; // pause
			case 320 -> 98; // numpad 0
			case 330 -> 99; // numpad .
			case 331 -> 84; // numpad /
			case 332 -> 85; // numpad *
			case 333 -> 86; // numpad -
			case 334 -> 87; // numpad +
			case 335 -> 88; // numpad enter
			case 336 -> 103; // numpad =
			case 340 -> 225; // left shift
			case 341 -> 224; // left control
			case 342 -> 226; // left alt
			case 343 -> 227; // left super
			case 344 -> 229; // right shift
			case 345 -> 228; // right control
			case 346 -> 230; // right alt
			case 347 -> 231; // right super
			case 348 -> 118; // menu
			default -> -1;
		};
	}
}
