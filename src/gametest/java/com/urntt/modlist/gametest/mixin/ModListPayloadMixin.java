package com.urntt.modlist.gametest.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.modlist.gametest.TestModProtocols;
import net.minecraft.network.protocol.common.custom.ModListPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fills the vanilla mod list the client sends, as a mod loader might, so the tests see what modlist removes from it.
 */
@Mixin(ModListPayload.class)
abstract class ModListPayloadMixin {
	@ModifyReturnValue(method = "createClient", at = @At("RETURN"))
	private static ModListPayload modlistGametest$fill(final ModListPayload original) {
		return new ModListPayload(TestModProtocols.modList());
	}
}
