package com.urntt.modlist.session;

import com.urntt.modlist.config.ReportMode;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;

/**
 * Rewrites the client's answer to the server's Fabric Mod Protocol request: the protocols the client supports among
 * those the server announced, and the protocols the client requires on the server that the server lacks.
 *
 * <p>A protocol belongs to a mod namespace like a channel does: {@code mod:<id>}, the protocol Fabric API gives a mod
 * that declares no ID, belongs to {@code <id>}, and any other protocol to its own namespace. The report mode applies
 * to protocols as to channels, with two differences: Mimic Server compares protocols with the server's protocols
 * rather than its channels, and fakes only claim protocols the server announced, because the answer only covers
 * those.
 */
public final class ModProtocolRewriter {
	/** The namespace of the protocols Fabric API derives from mod IDs ({@code ModProtocolIds.MOD}). */
	static final String MOD_NAMESPACE = "mod";

	private ModProtocolRewriter() {
	}

	/** The mod namespace {@code protocol} belongs to. */
	public static String namespaceOf(final Identifier protocol) {
		return MOD_NAMESPACE.equals(protocol.getNamespace()) ? protocol.getPath() : protocol.getNamespace();
	}

	/**
	 * Applies {@code plan} to the client's answer.
	 *
	 * @param supported the protocols the client supports among those the server announced, with the client's versions
	 * @param missingServer the protocols the client requires on the server that the server lacks or has in another
	 *        version
	 * @param serverProtocols the protocols the server announced, with the server's versions
	 * @param serverChannels the channels the server has announced so far
	 */
	public static Result rewrite(final Map<Identifier, String> supported, final List<Identifier> missingServer,
			final ReportPlan plan, final Map<Identifier, String> serverProtocols,
			final Collection<Identifier> serverChannels) {
		if (plan.mode() == ReportMode.ACTUAL) {
			return new Result(Map.copyOf(supported), List.copyOf(missingServer), Set.of(), Set.of());
		}

		Map<Identifier, String> reported = new LinkedHashMap<>();
		Set<Identifier> hidden = new LinkedHashSet<>();
		supported.forEach((id, version) -> {
			if (isHidden(id, plan, serverProtocols, serverChannels)) {
				hidden.add(id);
			} else {
				reported.put(id, version);
			}
		});

		Set<Identifier> faked = new LinkedHashSet<>();
		serverProtocols.forEach((id, version) -> {
			if (!reported.containsKey(id) && plan.fakesAnnounced(id, namespaceOf(id))) {
				reported.put(id, version);
				faked.add(id);
			}
		});
		hidden.removeAll(faked);

		List<Identifier> reportedMissing = missingServer.stream()
				.filter(id -> {
					if (faked.contains(id) || isHidden(id, plan, serverProtocols, serverChannels)) {
						hidden.add(id);
						return false;
					}
					return true;
				})
				.toList();
		return new Result(Map.copyOf(reported), reportedMissing, Set.copyOf(hidden), Set.copyOf(faked));
	}

	private static boolean isHidden(final Identifier protocol, final ReportPlan plan,
			final Map<Identifier, String> serverProtocols, final Collection<Identifier> serverChannels) {
		String namespace = namespaceOf(protocol);
		if (!ChannelEntries.isHideable(namespace)) {
			return false;
		}
		if (plan.mode() == ReportMode.SERVER) {
			return !serverProtocols.containsKey(protocol);
		}
		return plan.isHidden(namespace, serverChannels);
	}

	/**
	 * @param supported the protocols to report as supported, with versions
	 * @param missingServer the protocols to report as missing on the server
	 * @param hidden the real entries left out of the answer
	 * @param faked the protocols claimed with the server's version although the client does not support them
	 */
	public record Result(Map<Identifier, String> supported, List<Identifier> missingServer, Set<Identifier> hidden,
			Set<Identifier> faked) {
	}
}
