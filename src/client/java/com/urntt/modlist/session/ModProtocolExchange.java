package com.urntt.modlist.session;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.fabric.impl.modprotocol.ModProtocolImpl;
import net.fabricmc.fabric.impl.modprotocol.ModProtocolManager;
import net.fabricmc.fabric.impl.modprotocol.RemoteModProtocol;
import net.fabricmc.fabric.impl.modprotocol.payload.ClientboundModProtocolRequestPayload;
import net.fabricmc.fabric.impl.modprotocol.payload.ServerboundModProtocolResponsePayload;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * A session's part in Fabric API's Mod Protocol exchange, which uses Fabric API's internal classes.
 *
 * <p>During configuration the server sends its protocols and asks the client which it supports. Fabric API's client
 * disconnects itself when it lacks a protocol the server requires or a local mod requires a protocol the server lacks,
 * both when the server asks and, for the latter, when it does not ask at all. The server itself only stores the
 * answer. So the client joins despite mismatches when the request no longer asks it to disconnect and the server's
 * versions are known before the known packs arrive, and the answer is rewritten like the channel registrations.
 */
final class ModProtocolExchange {
	private ModProtocolExchange() {
	}

	/** Records the server's request and returns the packet to handle instead, which may be {@code packet} itself. */
	static Packet<?> onRequest(final ConnectionSession session, final ClientboundModProtocolRequestPayload request,
			final Packet<?> packet) {
		Map<Identifier, ModProtocolEntry> serverProtocols = new LinkedHashMap<>();
		for (RemoteModProtocol protocol : request.entries()) {
			serverProtocols.put(protocol.id(), new ModProtocolEntry(protocol.id(), protocol.name(),
					localVersion(protocol.id()), protocol.version()));
		}
		ModProtocolManager.ValidationResult result = ModProtocolManager.validateClient(request.entries());
		session.recordModProtocolRequest(serverProtocols, result.supportedRemote());
		if (result.isSuccess() || !session.profile().ignoreModProtocolMismatches()) {
			return packet;
		}

		List<ModProtocolEntry> mismatches = new ArrayList<>();
		for (RemoteModProtocol protocol : result.missingLocal()) {
			mismatches.add(new ModProtocolEntry(protocol.id(), protocol.name(), localVersion(protocol.id()),
					protocol.version()));
		}
		for (RemoteModProtocol protocol : result.missingRemote()) {
			// Fabric API leaves the version blank when the server lacks the protocol.
			mismatches.add(new ModProtocolEntry(protocol.id(), protocol.name(), localVersion(protocol.id()),
					protocol.version().isEmpty() ? null : protocol.version()));
		}
		session.setIgnoredModProtocolMismatches(mismatches);
		return request.disconnect()
				? new ClientboundCustomPayloadPacket(new ClientboundModProtocolRequestPayload(request.entries(), false))
				: packet;
	}

	/**
	 * Called before the known packs are handled, which is where Fabric API disconnects from a server that never
	 * confirmed the protocols local mods require on it.
	 */
	static void beforeKnownPacks(final ConnectionSession session) {
		if (!session.profile().ignoreModProtocolMismatches() || ModProtocolManager.REQUIRED_ON_SERVER.isEmpty()) {
			return;
		}
		PacketContext context = session.connection().getPacketContext();
		if (context.get(ModProtocolManager.REMOTE_MOD_VERSIONS_KEY) != null) {
			return;
		}
		if (session.serverModProtocols() == null) {
			List<ModProtocolEntry> mismatches = new ArrayList<>();
			for (RemoteModProtocol protocol : ModProtocolManager.REQUIRED_ON_SERVER) {
				mismatches.add(new ModProtocolEntry(protocol.id(), protocol.name(), localVersion(protocol.id()), null));
			}
			session.setIgnoredModProtocolMismatches(mismatches);
		}
		context.set(ModProtocolManager.REMOTE_MOD_VERSIONS_KEY, session.supportedServerModProtocols());
	}

	/** Rewrites the client's answer. It is always sent, because the server waits for it. */
	static ServerboundModProtocolResponsePayload rewriteResponse(final ConnectionSession session,
			final ServerboundModProtocolResponsePayload response) {
		Map<Identifier, String> serverVersions = new HashMap<>();
		Map<Identifier, ModProtocolEntry> serverProtocols = session.serverModProtocols();
		if (serverProtocols != null) {
			serverProtocols.forEach((id, entry) -> serverVersions.put(id, entry.serverVersion()));
		}
		ModProtocolRewriter.Result result = ModProtocolRewriter.rewrite(response.supported(), response.missingServer(),
				session.plan(), serverVersions, session.serverChannels());
		session.recordModProtocolAnswer(result);
		return new ServerboundModProtocolResponsePayload(new HashMap<>(result.supported()),
				new ArrayList<>(result.missingServer()));
	}

	private static @Nullable String localVersion(final Identifier id) {
		ModProtocolImpl local = ModProtocolManager.LOCAL_MOD_PROTOCOLS_BY_ID.get(id);
		return local != null ? local.version() : null;
	}
}
