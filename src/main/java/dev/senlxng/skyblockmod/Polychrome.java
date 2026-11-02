package dev.senlxng.skyblockmod;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared constants. */
public final class Polychrome {
	public static final String MOD_ID = "polychrome";
	public static final String NAME = "Polychrome";
	public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

	/** Mod version from fabric.mod.json, read once. */
	public static final String VERSION = FabricLoader.getInstance()
			.getModContainer(MOD_ID)
			.map(c -> c.getMetadata().getVersion().getFriendlyString())
			.orElse("dev");

	private Polychrome() {
	}
}
