package com.urntt.modlist.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.impl.modprotocol.ModProtocolManager;
import net.fabricmc.fabric.impl.modprotocol.RemoteModProtocol;
import net.minecraft.network.protocol.common.custom.PropertyMap;
import net.minecraft.resources.Identifier;

/**
 * Fabric Mod Protocols and mod list entries the tests make the client and the local dedicated server disagree on.
 * They run in the same JVM and share every mod, so by themselves they always match.
 */
public final class TestModProtocols {
	/** The protocol the test mod declares in its {@code fabric.mod.json}. */
	public static final Identifier SHARED = Identifier.fromNamespaceAndPath(TestPayloads.NAMESPACE, "shared");
	/** A protocol only the server announces, as Fabric API names the protocol of a mod that declares no ID. */
	public static final Identifier GHOST = Identifier.fromNamespaceAndPath("mod", "modlist_ghost");
	public static final String GHOST_VERSION = "1.0.0";
	/** A protocol the client requires on the server, which the server does not announce. */
	public static final Identifier NEEDS_SERVER = Identifier.fromNamespaceAndPath(TestPayloads.NAMESPACE, "needs_server");

	/** The entries the client's vanilla mod list carries: one in the test mod's namespace and one in another. */
	public static final Identifier MOD_LIST_HIDEABLE = Identifier.fromNamespaceAndPath(TestPayloads.NAMESPACE, "client");
	public static final Identifier MOD_LIST_OTHER = Identifier.fromNamespaceAndPath("examplemod", "client");

	private static final RemoteModProtocol NEEDS_SERVER_REQUIREMENT = new RemoteModProtocol(NEEDS_SERVER,
			"modlist test requirement", "1.0.0", "*");

	/** How the server announces {@link #GHOST}. */
	public enum Ghost {
		ABSENT,
		/** Announced without requirement, so the client may lack it. */
		OPTIONAL,
		/** Announced with a version requirement, so Fabric API's client disconnects itself without it. */
		REQUIRED
	}

	private static volatile Ghost ghost = Ghost.ABSENT;

	private TestModProtocols() {
	}

	public static void setGhost(final Ghost ghost) {
		TestModProtocols.ghost = ghost;
	}

	/** The protocols the server announces: its own, and the ghost if enabled. */
	public static List<RemoteModProtocol> announced(final List<RemoteModProtocol> protocols) {
		if (ghost == Ghost.ABSENT) {
			return protocols;
		}
		List<RemoteModProtocol> result = new ArrayList<>(protocols);
		result.add(new RemoteModProtocol(GHOST, "modlist ghost", GHOST_VERSION,
				ghost == Ghost.REQUIRED ? ">=" + GHOST_VERSION : ""));
		return result;
	}

	/**
	 * Makes the client require {@link #NEEDS_SERVER} on the server, as a mod declaring {@code require_server} would.
	 * Call on the client thread between connections.
	 */
	public static void setRequireOnServer(final boolean require) {
		ModProtocolManager.REQUIRED_ON_SERVER.remove(NEEDS_SERVER_REQUIREMENT);
		if (require) {
			ModProtocolManager.REQUIRED_ON_SERVER.add(NEEDS_SERVER_REQUIREMENT);
		}
	}

	/** The vanilla mod list the client sends, which vanilla itself leaves empty. */
	public static Map<Identifier, PropertyMap> modList() {
		PropertyMap properties = new PropertyMap(Map.of(Identifier.withDefaultNamespace("version"), "1.0.0"));
		return Map.of(MOD_LIST_HIDEABLE, properties, MOD_LIST_OTHER, properties);
	}

	/** Restores the defaults: no ghost, no requirement on the server. Call on the client thread. */
	public static void reset() {
		setGhost(Ghost.ABSENT);
		setRequireOnServer(false);
	}
}
