package com.urntt.modlist.gametest.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.modlist.gametest.TestModProtocols;
import java.util.List;
import net.fabricmc.fabric.impl.modprotocol.ModProtocolManager;
import net.fabricmc.fabric.impl.modprotocol.RemoteModProtocol;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Adds the ghost protocol to the Mod Protocol request the local dedicated server sends.
 */
@Mixin(ModProtocolManager.SyncConfigurationTask.class)
abstract class SyncConfigurationTaskMixin {
	@ModifyExpressionValue(method = "start", at = @At(value = "FIELD",
			target = "Lnet/fabricmc/fabric/impl/modprotocol/ModProtocolManager;SYNCED_PROTOCOLS:Ljava/util/List;"))
	private List<RemoteModProtocol> modlistGametest$addGhost(final List<RemoteModProtocol> protocols) {
		return TestModProtocols.announced(protocols);
	}
}
