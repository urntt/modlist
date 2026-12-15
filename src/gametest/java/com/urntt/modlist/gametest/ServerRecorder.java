package com.urntt.modlist.gametest;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.impl.modprotocol.payload.ServerboundModProtocolResponsePayload;
import net.fabricmc.fabric.impl.networking.CommonRegisterPayload;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.ModListPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * What the local dedicated server received from the client, recorded on the server's side of the connection.
 */
public final class ServerRecorder {
	private static volatile @Nullable String brand;
	private static final AtomicInteger REGISTRATIONS = new AtomicInteger();
	private static final AtomicInteger PROBES = new AtomicInteger();
	private static final Set<Identifier> PAYLOAD_TYPES = ConcurrentHashMap.newKeySet();
	private static volatile @Nullable ServerboundModProtocolResponsePayload modProtocolResponse;
	private static volatile @Nullable Set<Identifier> modList;

	private ServerRecorder() {
	}

	public static void reset() {
		brand = null;
		REGISTRATIONS.set(0);
		PROBES.set(0);
		PAYLOAD_TYPES.clear();
		modProtocolResponse = null;
		modList = null;
	}

	public static void record(final CustomPacketPayload payload) {
		PAYLOAD_TYPES.add(payload.type().id());
		if (payload instanceof BrandPayload brandPayload) {
			brand = brandPayload.brand();
		} else if (payload instanceof RegistrationPayload || payload instanceof CommonRegisterPayload) {
			REGISTRATIONS.incrementAndGet();
		} else if (payload instanceof ServerboundModProtocolResponsePayload response) {
			modProtocolResponse = response;
		} else if (payload instanceof ModListPayload list) {
			modList = Set.copyOf(list.entries().keySet());
		}
	}

	static void recordProbe() {
		PROBES.incrementAndGet();
	}

	/** The brand the server received, or {@code null} if none arrived. */
	public static @Nullable String brand() {
		return brand;
	}

	/** The number of channel registrations the server received. */
	public static int registrations() {
		return REGISTRATIONS.get();
	}

	/** The number of probe payloads the server handled. */
	public static int probes() {
		return PROBES.get();
	}

	/** The protocols the client said it supports, with versions, or {@code null} if it sent no Mod Protocol answer. */
	public static @Nullable Map<Identifier, String> supportedModProtocols() {
		ServerboundModProtocolResponsePayload response = modProtocolResponse;
		return response != null ? Map.copyOf(response.supported()) : null;
	}

	/** The protocols the client said the server lacks, or {@code null} if it sent no Mod Protocol answer. */
	public static @Nullable List<Identifier> missingServerModProtocols() {
		ServerboundModProtocolResponsePayload response = modProtocolResponse;
		return response != null ? List.copyOf(response.missingServer()) : null;
	}

	/** The entries of the vanilla mod list the server received, or {@code null} if none arrived. */
	public static @Nullable Set<Identifier> modList() {
		return modList;
	}

	/** The types of all custom payloads the server received. */
	public static Set<Identifier> payloadTypes() {
		return Set.copyOf(PAYLOAD_TYPES);
	}
}
