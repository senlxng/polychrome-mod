package dev.senlxng.skyblockmod.party;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartyChatTest {
	private static final String ME = "Me_Player";

	/** The blocks of samples/party_chat.txt, each one chat message. */
	static List<String> samples() throws IOException {
		try (InputStream in = PartyChatTest.class.getResourceAsStream("/samples/party_chat.txt")) {
			String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			List<String> lines = new ArrayList<>();
			for (String l : text.split("\n")) {
				if (!l.startsWith("#")) {
					lines.add(l);
				}
			}
			List<String> blocks = new ArrayList<>();
			for (String b : String.join("\n", lines).split("\n=====\n")) {
				blocks.add(b.strip());
			}
			return blocks;
		}
	}

	private static String names(Party p) {
		StringBuilder sb = new StringBuilder();
		for (Party.Member m : p.members()) {
			// role L(eader) / D (moderator) / M(ember); online + / offline - / unknown ?
			sb.append(sb.isEmpty() ? "" : " ").append(m.name()).append(':')
					.append("LDM".charAt(m.role().ordinal())).append("+-?".charAt(m.online().ordinal()));
		}
		return sb.toString();
	}

	@Test
	void samplesStepByStep() throws IOException {
		List<String> s = samples();
		Party p = new Party();

		assertTrue(PartyChat.apply(p, s.get(0), ME)); // /pl
		assertTrue(p.inParty());
		assertEquals("Leaderguy:L+ Modgal:D+ Plainjoe:M- Me_Player:M+", names(p));
		assertEquals("Leaderguy", p.leader());

		assertTrue(PartyChat.apply(p, s.get(1), ME)); // Newbie joined
		assertEquals(Party.Online.ONLINE, p.find("Newbie").online());
		assertEquals(5, p.size());

		assertTrue(PartyChat.apply(p, s.get(2), ME)); // Plainjoe left
		assertNull(p.find("plainjoe"));

		assertTrue(PartyChat.apply(p, s.get(3), ME)); // transferred to Modgal
		assertEquals("Modgal", p.leader());
		assertEquals(Party.Role.MODERATOR, p.find("Leaderguy").role());

		assertTrue(PartyChat.apply(p, s.get(4), ME)); // I'm promoted to moderator
		assertEquals(Party.Role.MODERATOR, p.find(ME).role());

		assertTrue(PartyChat.apply(p, s.get(5), ME)); // Leaderguy disconnected
		assertEquals(Party.Online.OFFLINE, p.find("Leaderguy").online());

		assertFalse(PartyChat.apply(p, s.get(6), ME)); // party chat from someone we know: no change
		assertEquals("Modgal:L+ Leaderguy:D- Me_Player:D+ Newbie:M+", names(p));
	}

	@Test
	void plainOnlineDotsAreRead() {
		Party p = new Party();
		PartyChat.apply(p, "§6Party Members (2)\n§eParty Leader: §7Bob §c●\n§eParty Members: §a[VIP] Amy §a●", ME);
		assertEquals("Bob:L- Amy:M+", names(p));
	}

	@Test
	void joiningSomeoneElsesParty() {
		Party p = new Party();
		assertTrue(PartyChat.apply(p, "§eYou have joined §b[MVP§c+§b] Host§e's party!", ME));
		PartyChat.apply(p, "§eYou'll be partying with: §a[VIP] Amy§e, §7Bob§e, §6[MVP++] Cat", ME);
		assertEquals("Host", p.leader());
		assertEquals(5, p.size());
		assertEquals(Party.Role.MEMBER, p.find("Cat").role());
	}

	@Test
	void myInviteMakesMeTheLeader() {
		Party p = new Party();
		PartyChat.apply(p, "§b[MVP§c+§b] Me_Player §einvited §7Bob §eto the party! They have §c60 §eseconds to accept.", ME);
		assertEquals(ME, p.leader());
		assertNull(p.find("Bob")); // not in yet
		PartyChat.apply(p, "§7Bob §ejoined the party.", ME);
		assertEquals("Me_Player:L+ Bob:M+", names(p));
	}

	@Test
	void someoneJoinsAPartyWeDidntKnowAbout() {
		Party p = new Party();
		PartyChat.apply(p, "§7Bob §ejoined the party.", ME);
		assertTrue(p.inParty());
		assertNull(p.leader()); // unknown until /pl
		assertEquals(2, p.size());
		PartyChat.apply(p, "§dParty Finder §f> §aAmy §ejoined the dungeon group! (§bMage Level 32§e)", ME);
		assertEquals(3, p.size());
	}

	@Test
	void transferBecauseLeaderLeftAndOfflineKicks() {
		Party p = new Party();
		PartyChat.apply(p, "§6Party Members (3)\n§eParty Leader: §7A §a●\n§eParty Members: §7B §a● §7C §c●", ME);
		PartyChat.apply(p, "§eThe party was transferred to §7B §ebecause §7A §eleft", ME);
		assertEquals("B", p.leader());
		assertNull(p.find("A"));
		PartyChat.apply(p, "§eKicked §7C §ebecause they were offline.", ME);
		assertEquals(Party.Role.LEADER, p.find("B").role());
		assertEquals(1, p.size());
		PartyChat.apply(p, "§7B §ehas promoted §7Z §eto Party Leader", ME);
		assertEquals("Z", p.leader());
		assertEquals(Party.Role.MODERATOR, p.find("B").role());
		PartyChat.apply(p, "§7Z §ehas demoted §7B §eto Party Member", ME);
		assertEquals(Party.Role.MEMBER, p.find("B").role());
		PartyChat.apply(p, "§eThe party leader, §7Z §ehas disconnected, they have §c5 §eminutes to rejoin before the party is disbanded.", ME);
		assertEquals(Party.Online.OFFLINE, p.find("Z").online());
		PartyChat.apply(p, "§eThe party leader §7Z §ehas rejoined.", ME);
		assertEquals(Party.Online.ONLINE, p.find("Z").online());
	}

	@Test
	void everyWayOutClearsTheParty() {
		String[] outs = {
				"§cYou are not currently in a party.",
				"§eYou left the party.",
				"§eYou have been kicked from the party by §b[MVP§c+§b] Host",
				"§b[MVP§c+§b] Host §ehas disbanded the party!",
				"§eThe party was disbanded because all invites expired and the party was empty.",
		};
		for (String out : outs) {
			Party p = new Party();
			PartyChat.apply(p, "§7Bob §ejoined the party.", ME);
			assertTrue(PartyChat.apply(p, out, ME), out);
			assertFalse(p.inParty(), out);
			assertEquals(0, p.size(), out);
		}
	}

	@Test
	void unrelatedAndBrokenLinesChangeNothing() {
		Party p = new Party();
		assertFalse(PartyChat.apply(p, "§aYou earned 12 coins!", ME));
		assertFalse(PartyChat.apply(p, "Guild > Bob: party at 5?", ME));
		assertFalse(PartyChat.apply(p, null, ME));
		assertFalse(PartyChat.apply(p, "§eParty Members: §", ME));
		assertFalse(PartyChat.apply(p, "Party Leader: ●●●", ME));
		assertFalse(p.inParty());
	}

	@Test
	void commandsAreExactAndNamesChecked() {
		assertEquals("pl", PartyActions.command(PartyActions.Action.LIST, null));
		assertEquals("p warp", PartyActions.command(PartyActions.Action.WARP, null));
		assertEquals("p kick Bob_2", PartyActions.command(PartyActions.Action.KICK, "Bob_2"));
		assertEquals("p invite Amy", PartyActions.command(PartyActions.Action.INVITE, "  Amy "));
		assertNull(PartyActions.command(PartyActions.Action.INVITE, "Amy; p disband"));
		assertNull(PartyActions.command(PartyActions.Action.TRANSFER, ""));
		assertNull(PartyActions.command(PartyActions.Action.PROMOTE, "waytoolongname_12345"));
		assertTrue(PartyActions.Action.DISBAND.risky());
		assertFalse(PartyActions.Action.WARP.risky());
	}
}
