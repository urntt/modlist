package com.urntt.modlist.session;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * A Fabric Mod Protocol as one side of a connection has it.
 *
 * @param id the protocol's identifier
 * @param name the name of the mod that declares it
 * @param clientVersion this client's version, or {@code null} if this client does not have the protocol
 * @param serverVersion the server's version, or {@code null} if the server did not announce the protocol
 */
public record ModProtocolEntry(Identifier id, String name, @Nullable String clientVersion,
		@Nullable String serverVersion) {
}
