package dev.senlxng.skyblockmod.skyblock;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Loads sample text from src/test/resources/samples. */
final class Samples {
	private Samples() {
	}

	static String[] lines(String name) {
		try (InputStream in = Samples.class.getResourceAsStream("/samples/" + name)) {
			if (in == null) {
				throw new IllegalArgumentException("Missing sample " + name);
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n", -1);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	/** Parses a scoreboard sample: first line is the title, the rest are the lines. */
	static ContextData scoreboard(String name) {
		String[] all = lines(name);
		String[] body = new String[all.length - 1];
		System.arraycopy(all, 1, body, 0, body.length);
		ContextData data = new ContextData();
		ScoreboardParser.parse(all[0], body, body.length, data);
		return data;
	}
}
