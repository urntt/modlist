package com.urntt.modlist.gametest;

import static com.urntt.modlist.gametest.GameTestSupport.LOGGER;
import static com.urntt.modlist.gametest.GameTestSupport.check;
import static com.urntt.modlist.gametest.GameTestSupport.checkEquals;
import static com.urntt.modlist.gametest.GameTestSupport.configure;
import static com.urntt.modlist.gametest.GameTestSupport.resetConfig;
import static com.urntt.modlist.gametest.GameTestSupport.resetOneConfig;
import static com.urntt.modlist.gametest.GameTestSupport.resetProfile;
import static com.urntt.modlist.gametest.GameTestSupport.setOneConfig;

import com.urntt.modlist.ModListClient;
import com.urntt.modlist.compat.OneConfigBridge;
import com.urntt.modlist.config.ConfigMode;
import com.urntt.modlist.config.ModListConfigScreen;
import com.urntt.modlist.config.Profile;
import com.urntt.modlist.config.ReportMode;
import com.urntt.modlist.config.ServerReportScreen;
import com.urntt.modlist.gametest.mixin.DisconnectedScreenAccessor;
import com.urntt.modlist.registry.RegistrySyncFilter;
import com.urntt.modlist.session.ConnectionSession;
import com.urntt.modlist.session.LocalChannels;
import com.urntt.modlist.session.ModProtocolEntry;
import com.urntt.modlist.session.SessionManager;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;

/**
 * Connects to a local dedicated server, which runs in the same JVM, and checks on the server's side what the client
 * reports in each report mode and configuration mode, and on the client's side how it handles registry entries it
 * does not have.
 */
@SuppressWarnings("UnstableApiUsage")
public final class ModListMultiplayerGameTest implements FabricClientGameTest {
	/** The address the test server profile matches; the client connects to {@code localhost:<port>}. */
	private static final String ADDRESS = "localhost";
	private static final Identifier FAKE_HANDSHAKE = Identifier.fromNamespaceAndPath("fakemod", "handshake");
	private static final Identifier BRAND = Identifier.withDefaultNamespace("brand");
	/** Since 26.4, the vanilla client reports its mods in this payload, with no entries. */
	private static final Identifier MOD_LIST = Identifier.withDefaultNamespace("mod_list");
	private static final String SECRET = TestPayloads.NAMESPACE + ".secret";
	private static final String CUSTOM_BRAND = "lunarclient";

	@Override
	public void runTest(final ClientGameTestContext context) {
		resetConfig(context);
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			checkCustomServerProfile(context, server);
			checkDefaultProfile(context, server);
			checkMimicVanilla(context, server);
			checkMimicServer(context, server);
			checkModProtocols(context, server);
			checkRefusedWithHint(context, server);
			checkDisabled(context, server);
			if (OneConfigBridge.isAvailable()) {
				checkOneConfigMode(context, server);
			}
		}
		GhostEntries.setEnabled(false);
		resetConfig(context);
	}

	/**
	 * A server profile in custom mode: a custom brand, a hidden namespace, fake channels, and ignored registry entries
	 * shown as configured placeholders.
	 */
	private static void checkCustomServerProfile(final ClientGameTestContext context,
			final TestDedicatedServerContext server) {
		configure(context, config -> {
			Profile profile = config.addServerProfile(ADDRESS).profile();
			profile.setIgnoreUnknownRegistryEntries(true);
			profile.setPlaceholders(Map.of("minecraft:block", "minecraft:barrier", "minecraft:item", "minecraft:barrier"));
			profile.setReportMode(ReportMode.CUSTOM);
			profile.setBrand(CUSTOM_BRAND);
			profile.setHiddenNamespaces(List.of(TestPayloads.NAMESPACE));
			profile.setFakeChannels(List.of(TestPayloads.SERVER_NAMESPACE, FAKE_HANDSHAKE.toString()));
		});
		GhostEntries.setEnabled(true);
		ServerRecorder.reset();

		GhostEntries.Layout layout;
		Item lastItem;
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			layout = Objects.requireNonNull(GhostEntries.layout(), "the server should have sent the ghost entries");
			lastItem = BuiltInRegistries.ITEM.getValue(layout.lastItem());

			checkEquals(CUSTOM_BRAND, ServerRecorder.brand(), "brand the server received");
			check(!canSend(server, TestPayloads.ClientChannel.TYPE.id()), "a hidden channel must not reach the server");
			check(canSend(server, TestPayloads.Mirrored.TYPE.id()), "a fake namespace should mirror the server's channel");
			check(canSend(server, FAKE_HANDSHAKE), "a fake channel identifier should be claimed");
			check(canSend(server, TestPayloads.ClientOnly.TYPE.id()), "channels that are not hidden should be reported");
			checkProbe(context, 0, "with the probe's namespace hidden");
			checkEquals(Map.of(), ServerRecorder.supportedModProtocols(), "a hidden mod's Mod Protocol must not reach the server");
			checkEquals(Set.of(TestModProtocols.MOD_LIST_OTHER), ServerRecorder.modList(),
					"the mod list without the entries of a hidden namespace");

			context.runOnClient(client -> {
				int lastId = layout.lastId();
				checkEquals(Items.BARRIER, BuiltInRegistries.ITEM.byId(lastId), "item at the raw ID of an unknown entry");
				checkEquals(lastId + 1, BuiltInRegistries.ITEM.getId(lastItem), "raw ID of the item the server moved");
				checkEquals(Items.BARRIER, BuiltInRegistries.ITEM.byId(lastId + 2), "item at the server's last raw ID");
				check(BuiltInRegistries.ITEM.stream().count() > lastId, "the item registry should still iterate");
				checkEquals(Blocks.BARRIER.defaultBlockState(), Block.BLOCK_STATE_REGISTRY.byId(Block.BLOCK_STATE_REGISTRY.size() + 10),
						"block state at an unknown ID");

				ConnectionSession session = Objects.requireNonNull(SessionManager.current(), "session");
				RegistrySyncFilter.Result ignored = Objects.requireNonNull(session.ignoredRegistryContent(), "ignored content");
				checkEquals(List.of(GhostEntries.MIDDLE_ITEM, GhostEntries.TAIL_ITEM),
						ignored.droppedEntries().get(BuiltInRegistries.ITEM.key().identifier()), "ignored items");
				checkEquals(List.of(GhostEntries.UNKNOWN_REGISTRY), ignored.droppedRegistries(), "ignored registries");
				checkEquals(Set.of(TestModProtocols.SHARED), session.hiddenModProtocols(), "hidden Mod Protocols");
				checkEquals(Set.of(TestModProtocols.MOD_LIST_HIDEABLE), session.hiddenModListEntries(), "hidden mod list entries");
				LOGGER.info("Joined with {} ignored registry entries and {} ignored registries; hidden {}, faked {}",
						ignored.droppedEntryCount(), ignored.droppedRegistries().size(), session.hiddenChannels(),
						session.fakedChannels());
			});

			List<String> lines = signRoundTrip(context, server);
			LOGGER.info("Sign lines the server received with the test namespace hidden: {}", lines);
			checkEquals(SECRET, lines.getFirst(), "a hidden mod's translation key sent back from a sign");
			checkEquals("Stone", lines.get(1), "a vanilla translation sent back from a sign");

			context.getInput().setCursorPos(0, 0);
			context.takeScreenshot("modlist-join-notices");
			context.setScreen(() -> new ServerReportScreen(new ModListConfigScreen(null), ModListClient.config()));
			context.takeScreenshot("modlist-server-report");
			// Scroll with the cursor over the report, then park it again for the screenshot.
			double[] centre = context.computeOnClient(client -> new double[] {client.getWindow().getScreenWidth() / 2.0,
					client.getWindow().getScreenHeight() / 2.0});
			context.getInput().setCursorPos(centre[0], centre[1]);
			context.getInput().scroll(-100);
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(2);
			context.takeScreenshot("modlist-server-report-bottom");
			context.setScreen(() -> null);
		}

		waitForDisconnect(context, server);
		context.runOnClient(client -> {
			checkEquals(layout.lastId(), BuiltInRegistries.ITEM.getId(lastItem), "the item's raw ID after disconnecting");
			checkEquals(lastItem, BuiltInRegistries.ITEM.byId(layout.lastId()), "the item at its raw ID after disconnecting");
			check(Block.BLOCK_STATE_REGISTRY.byId(Block.BLOCK_STATE_REGISTRY.size() + 10) == null,
					"unknown block state IDs resolve to nothing after disconnecting");
		});
		GhostEntries.setEnabled(false);
		LOGGER.info("Custom server profile checked");
	}

	/** Without a matching server profile, the default profile reports the real mods. */
	private static void checkDefaultProfile(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		configure(context, config -> config.serverProfiles().forEach(config::removeServerProfile));
		ServerRecorder.reset();
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			checkEquals("fabric", ServerRecorder.brand(), "brand the server received");
			check(canSend(server, TestPayloads.ClientChannel.TYPE.id()), "the real channel should be reported");
			check(!canSend(server, TestPayloads.Mirrored.TYPE.id()) && !canSend(server, FAKE_HANDSHAKE),
					"nothing should be faked");
			checkProbe(context, 1, "with nothing hidden");
			checkEquals(Map.of(TestModProtocols.SHARED, "1.0.0"), ServerRecorder.supportedModProtocols(),
					"Mod Protocols the client reports with nothing hidden");
			checkEquals(List.of(), ServerRecorder.missingServerModProtocols(), "Mod Protocols the server lacks");
			checkEquals(TestModProtocols.modList().keySet(), ServerRecorder.modList(), "the mod list with nothing hidden");
			check(context.computeOnClient(client -> Objects.requireNonNull(SessionManager.current()).ignoredRegistryContent() == null),
					"nothing should be ignored");
			List<String> lines = signRoundTrip(context, server);
			checkEquals("Secret Translation", lines.getFirst(), "a translation of a mod that is not hidden");
		}
		waitForDisconnect(context, server);
		LOGGER.info("Default profile checked");
	}

	/** "Mimic Vanilla" reports the vanilla brand and nothing else. */
	private static void checkMimicVanilla(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		configure(context, config -> config.defaultProfile().setReportMode(ReportMode.VANILLA));
		ServerRecorder.reset();
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			checkEquals("vanilla", ServerRecorder.brand(), "brand the server received");
			checkEquals(0, ServerRecorder.registrations(), "channel registrations the server received");
			Set<Identifier> visible = context.computeOnClient(client -> LocalChannels.all()).stream()
					.filter(channel -> canSend(server, channel))
					.collect(Collectors.toSet());
			checkEquals(Set.of(), visible, "client channels the server can send to");
			checkProbe(context, 0, "when mimicking vanilla");
			checkEquals(Set.of(BRAND, MOD_LIST), ServerRecorder.payloadTypes(), "custom payloads the server received");
			checkEquals(Set.of(), ServerRecorder.modList(), "the mod list when mimicking vanilla");
		}
		waitForDisconnect(context, server);
		LOGGER.info("Mimic Vanilla checked");
	}

	/** "Mimic Server" claims the server's channels and hides the client's other mods. */
	private static void checkMimicServer(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		configure(context, config -> config.defaultProfile().setReportMode(ReportMode.SERVER));
		TestModProtocols.setGhost(TestModProtocols.Ghost.OPTIONAL);
		ServerRecorder.reset();
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			checkEquals("fabric", ServerRecorder.brand(), "brand the server received");
			check(canSend(server, TestPayloads.Mirrored.TYPE.id()), "the server's own channel should be claimed");
			check(!canSend(server, TestPayloads.ClientOnly.TYPE.id()), "a namespace the server lacks should be hidden");
			check(canSend(server, TestPayloads.ClientChannel.TYPE.id()), "a namespace the server has should be reported");
			checkEquals(Map.of(TestModProtocols.SHARED, "1.0.0", TestModProtocols.GHOST, TestModProtocols.GHOST_VERSION),
					ServerRecorder.supportedModProtocols(), "Mimic Server claims every Mod Protocol the server announced");
			// The mod list goes out when the login starts, before the server has announced anything.
			checkEquals(Set.of(), ServerRecorder.modList(), "the mod list when mimicking a server that announced nothing yet");
		} finally {
			TestModProtocols.setGhost(TestModProtocols.Ghost.ABSENT);
		}
		waitForDisconnect(context, server);
		LOGGER.info("Mimic Server checked");
	}

	/**
	 * Fabric API's client disconnects itself when it lacks a protocol the server requires and when the server lacks one
	 * a local mod requires, and the reason mentions the option to join anyway. With the option on, the client joins in
	 * both cases, and the answer to the server follows the report mode. Disabled mode leaves it all to Fabric API.
	 */
	private static void checkModProtocols(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		try {
			configure(context, config -> resetProfile(config.defaultProfile()));
			TestModProtocols.setGhost(TestModProtocols.Ghost.REQUIRED);
			String reason = disconnectReason(context, server, "modlist-protocol-refused");
			check(reason.contains("modlist ghost"), "the disconnect reason should name the protocol the client lacks");
			check(reason.contains(protocolHint(context)), "the disconnect reason should mention the option to ignore mismatches");

			TestModProtocols.setGhost(TestModProtocols.Ghost.ABSENT);
			context.runOnClient(client -> TestModProtocols.setRequireOnServer(true));
			reason = disconnectReason(context, server, "modlist-protocol-server-refused");
			check(reason.contains("modlist test requirement"), "the disconnect reason should name the protocol the server lacks");
			check(reason.contains(protocolHint(context)), "the reason for a server that lacks a protocol should mention the option");

			// Mimicking vanilla, the server cannot ask, so Fabric API disconnects before the known packs instead.
			configure(context, config -> config.defaultProfile().setReportMode(ReportMode.VANILLA));
			reason = disconnectReason(context, server, "modlist-protocol-unasked-refused");
			check(reason.contains("modlist test requirement") && reason.contains(protocolHint(context)),
					"the reason for a server that never asked should name the protocol and mention the option");
			configure(context, config -> config.defaultProfile().setReportMode(ReportMode.ACTUAL));

			configure(context, config -> config.defaultProfile().setIgnoreModProtocolMismatches(true));
			TestModProtocols.setGhost(TestModProtocols.Ghost.REQUIRED);
			ServerRecorder.reset();
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				checkEquals(Map.of(TestModProtocols.SHARED, "1.0.0"), ServerRecorder.supportedModProtocols(),
						"Mod Protocols the client reports after ignoring mismatches");
				checkEquals(List.of(TestModProtocols.NEEDS_SERVER), ServerRecorder.missingServerModProtocols(),
						"Mod Protocols the client reports the server lacks");
				checkEquals(List.of(TestModProtocols.GHOST, TestModProtocols.NEEDS_SERVER), ignoredMismatches(context),
						"the Mod Protocol mismatches the client joined despite");
				context.getInput().setCursorPos(0, 0);
				context.takeScreenshot("modlist-protocol-notices");
			}
			waitForDisconnect(context, server);

			configure(context, config -> {
				Profile profile = config.defaultProfile();
				profile.setReportMode(ReportMode.CUSTOM);
				profile.setHiddenNamespaces(List.of(TestPayloads.NAMESPACE));
				profile.setFakeChannels(List.of(TestModProtocols.GHOST.getPath()));
			});
			ServerRecorder.reset();
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				checkEquals(Map.of(TestModProtocols.GHOST, TestModProtocols.GHOST_VERSION), ServerRecorder.supportedModProtocols(),
						"custom mode claims the fake mod's protocol and hides the test mod's");
				checkEquals(List.of(), ServerRecorder.missingServerModProtocols(),
						"custom mode does not report what a hidden mod requires on the server");
				context.runOnClient(client -> checkEquals(Set.of(TestModProtocols.GHOST),
						Objects.requireNonNull(SessionManager.current()).fakedModProtocols(), "faked Mod Protocols"));
			}
			waitForDisconnect(context, server);

			configure(context, config -> {
				resetProfile(config.defaultProfile());
				config.defaultProfile().setIgnoreModProtocolMismatches(true);
				config.defaultProfile().setReportMode(ReportMode.VANILLA);
			});
			TestModProtocols.setGhost(TestModProtocols.Ghost.ABSENT);
			ServerRecorder.reset();
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				checkEquals(null, ServerRecorder.supportedModProtocols(), "the server cannot ask a client that mimics vanilla");
				checkEquals(List.of(TestModProtocols.NEEDS_SERVER), ignoredMismatches(context),
						"the protocols a local mod requires on a server that never asked");
			}
			waitForDisconnect(context, server);

			configure(context, config -> config.setMode(ConfigMode.DISABLED));
			TestModProtocols.setGhost(TestModProtocols.Ghost.REQUIRED);
			reason = disconnectReason(context, server, "modlist-protocol-refused-disabled");
			check(reason.contains("modlist ghost") && !reason.contains(protocolHint(context)),
					"in disabled mode Fabric API disconnects without mentioning modlist");
		} finally {
			TestModProtocols.setGhost(TestModProtocols.Ghost.ABSENT);
			configure(context, config -> {
				TestModProtocols.setRequireOnServer(false);
				config.setMode(ConfigMode.CUSTOM);
				resetProfile(config.defaultProfile());
			});
		}
		LOGGER.info("Mod Protocols checked");
	}

	private static List<Identifier> ignoredMismatches(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Objects.requireNonNull(SessionManager.current(), "session")
				.ignoredModProtocolMismatches().stream().map(ModProtocolEntry::id).toList());
	}

	private static String protocolHint(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Component.translatable("message.modlist.protocol_hint").getString());
	}

	/** Without ignoring unknown registry entries, Fabric API refuses the server, and the reason mentions the option. */
	private static void checkRefusedWithHint(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		configure(context, config -> resetProfile(config.defaultProfile()));
		String reason = refusalReason(context, server, "modlist-refused-with-hint");
		check(reason.contains(ignoreHint(context)), "the disconnect reason should mention the option to ignore unknown entries");
		LOGGER.info("Refusal hint checked");
	}

	/**
	 * In disabled mode nothing changes, even for a server with a profile that changes everything: the server sees the
	 * real brand and channels, and a server with unknown registry entries is refused without a hint.
	 */
	private static void checkDisabled(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		configure(context, config -> {
			config.setMode(ConfigMode.DISABLED);
			Profile profile = config.addServerProfile(ADDRESS).profile();
			profile.setIgnoreUnknownRegistryEntries(true);
			profile.setReportMode(ReportMode.CUSTOM);
			profile.setBrand(CUSTOM_BRAND);
			profile.setHiddenNamespaces(List.of(TestPayloads.NAMESPACE));
			profile.setFakeChannels(List.of(FAKE_HANDSHAKE.toString()));
		});
		ServerRecorder.reset();
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			checkEquals("fabric", ServerRecorder.brand(), "brand the server received in disabled mode");
			check(canSend(server, TestPayloads.ClientChannel.TYPE.id()), "the real channel should be reported in disabled mode");
			check(!canSend(server, FAKE_HANDSHAKE), "nothing should be faked in disabled mode");
			check(context.computeOnClient(client -> SessionManager.current() == null), "disabled mode should start no session");
			checkProbe(context, 1, "in disabled mode");
		}
		context.waitFor(client -> client.getConnection() == null);
		server.waitFor(s -> s.getPlayerList().getPlayers().isEmpty());

		String reason = refusalReason(context, server, "modlist-refused-disabled");
		check(!reason.contains(ignoreHint(context)), "the disconnect reason should not mention modlist in disabled mode");
		configure(context, config -> {
			config.serverProfiles().forEach(config::removeServerProfile);
			config.setMode(ConfigMode.CUSTOM);
		});
		LOGGER.info("Disabled mode checked");
	}

	/**
	 * Only runs with OneConfig installed. In OneConfig mode, OneConfig's settings replace the default profile, server
	 * profiles still apply, and the toggle on OneConfig's card turns the mod off.
	 */
	private static void checkOneConfigMode(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		configure(context, config -> {
			config.setMode(ConfigMode.ONECONFIG);
			resetProfile(config.defaultProfile());
			setOneConfig("reportMode", ReportMode.CUSTOM.ordinal());
			setOneConfig("brand", "oneconfigbrand");
		});
		try {
			checkEquals("oneconfigbrand", brandReceived(context, server), "brand from OneConfig's default profile");

			configure(context, config -> {
				Profile profile = config.addServerProfile(ADDRESS).profile();
				profile.setReportMode(ReportMode.CUSTOM);
				profile.setBrand(CUSTOM_BRAND);
			});
			checkEquals(CUSTOM_BRAND, brandReceived(context, server), "brand from a server profile in OneConfig mode");

			configure(context, config -> setOneConfig("enabled", false));
			checkEquals("fabric", brandReceived(context, server), "brand while OneConfig's card toggle is off");
		} finally {
			configure(context, config -> {
				resetOneConfig();
				config.serverProfiles().forEach(config::removeServerProfile);
				config.setMode(ConfigMode.CUSTOM);
			});
		}
		LOGGER.info("OneConfig mode checked");
	}

	/** Joins the server and returns the brand it received. */
	private static String brandReceived(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		ServerRecorder.reset();
		String brand;
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			brand = ServerRecorder.brand();
		}
		context.waitFor(client -> client.getConnection() == null);
		server.waitFor(s -> s.getPlayerList().getPlayers().isEmpty());
		return brand;
	}

	/**
	 * Connects while the server sends registry entries the client does not have, waits until the client is refused,
	 * and returns the disconnect reason.
	 */
	private static String refusalReason(final ClientGameTestContext context, final TestDedicatedServerContext server,
			final String screenshot) {
		GhostEntries.setEnabled(true);
		try {
			return disconnectReason(context, server, screenshot);
		} finally {
			GhostEntries.setEnabled(false);
		}
	}

	/** Connects, waits until the client is disconnected while joining, and returns the disconnect reason. */
	private static String disconnectReason(final ClientGameTestContext context, final TestDedicatedServerContext server,
			final String screenshot) {
		int port = server.computeOnServer(MinecraftServer::getPort);
		context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
				ServerAddress.parseString(ADDRESS + ":" + port),
				new ServerData(ADDRESS, ADDRESS + ":" + port, ServerData.Type.OTHER), false, null));
		context.waitForScreen(DisconnectedScreen.class);
		String reason = context.computeOnClient(client ->
				((DisconnectedScreenAccessor) Objects.requireNonNull(client.gui.screen())).modlistGametest$details().reason().getString());
		LOGGER.info("Disconnect reason ({}): {}", screenshot, reason.replace('\n', ' '));
		context.getInput().setCursorPos(0, 0);
		context.takeScreenshot(screenshot);
		context.setScreen(() -> null);
		server.waitFor(s -> s.getPlayerList().getPlayers().isEmpty());
		return reason;
	}

	private static String ignoreHint(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Component.translatable("message.modlist.ignore_hint").getString());
	}

	/** Sends a probe payload and waits until the server has handled {@code expected} of them. */
	private static void checkProbe(final ClientGameTestContext context, final int expected, final String situation) {
		context.runOnClient(client -> ClientPlayNetworking.send(new TestPayloads.Probe()));
		context.waitTicks(10);
		if (expected > 0) {
			context.waitFor(client -> ServerRecorder.probes() >= expected);
		}
		checkEquals(expected, ServerRecorder.probes(), "probe payloads the server handled " + situation);
	}

	private static boolean canSend(final TestDedicatedServerContext server, final Identifier channel) {
		return server.computeOnServer(s -> ServerPlayNetworking.canSend(onlyPlayer(s), channel));
	}

	private static ServerPlayer onlyPlayer(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/**
	 * Places a sign whose first line is the test mod's translation and whose second line is a vanilla translation, lets
	 * the client open and close its editor, and returns the lines the server received back.
	 */
	private static List<String> signRoundTrip(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		BlockPos pos = context.computeOnClient(client -> client.player.blockPosition().offset(2, 0, 0));
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			level.setBlockAndUpdate(pos, Blocks.OAK_SIGN.defaultBlockState());
			List<Component> messages = List.of(Component.translatable(SECRET), Component.translatable("block.minecraft.stone"),
					Component.empty(), Component.empty());
			((SignBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos)))
					.setText(new SignText(messages, messages, DyeColor.BLACK, false), SignTextSlot.FRONT);
		});
		context.waitFor(client -> client.level.getBlockEntity(pos) instanceof SignBlockEntity sign
				&& !sign.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString().isEmpty());

		server.runOnServer(s -> ((SignBlock) Blocks.OAK_SIGN).openTextEdit(onlyPlayer(s),
				(SignBlockEntity) Objects.requireNonNull(s.overworld().getBlockEntity(pos)), SignTextSlot.FRONT));
		context.waitForScreen(SignEditScreen.class);
		context.setScreen(() -> null);

		server.waitFor(s -> !(firstLine(s, pos).getContents() instanceof TranslatableContents));
		List<String> lines = server.computeOnServer(s -> ((SignBlockEntity) Objects.requireNonNull(s.overworld().getBlockEntity(pos)))
				.getText(SignTextSlot.FRONT).getMessages(false).stream().map(Component::getString).toList());
		server.runOnServer(s -> s.overworld().removeBlock(pos, false));
		return lines;
	}

	private static Component firstLine(final MinecraftServer server, final BlockPos pos) {
		return ((SignBlockEntity) Objects.requireNonNull(server.overworld().getBlockEntity(pos)))
				.getText(SignTextSlot.FRONT).getMessages(false).getFirst();
	}

	private static void waitForDisconnect(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		context.waitFor(client -> SessionManager.current() == null);
		server.waitFor(s -> s.getPlayerList().getPlayers().isEmpty());
	}
}
