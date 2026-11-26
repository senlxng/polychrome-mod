package dev.senlxng.skyblockmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** /poly and /po reach the same sub-commands as /polychrome (0.1.1-alpha). */
class CommandAliasTest {
	@Test
	void aliasesParseLikePolychrome() {
		CommandDispatcher<FabricClientCommandSource> d = new CommandDispatcher<>();
		PolychromeCommand.register(d);
		for (String cmd : new String[] {"polychrome status", "poly status", "po status", "po waypoint add Test Spot",
				"poly slayer reset all", "po", "poly"}) {
			ParseResults<FabricClientCommandSource> p = d.parse(cmd, null);
			assertTrue(p.getExceptions().isEmpty(), cmd + ": " + p.getExceptions());
			assertFalse(p.getReader().canRead(), cmd + ": not fully read at " + p.getReader().getCursor());
			assertNotNull(p.getContext().build(cmd).getLastChild().getCommand(), cmd + ": no command");
		}
	}
}
