package com.urntt.modlist.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.modlist.session.ConnectionSession;
import com.urntt.modlist.session.SessionManager;
import net.fabricmc.fabric.impl.modprotocol.ModProtocolManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Points to the option that joins despite Fabric Mod Protocol mismatches in the messages Fabric API's client shows when
 * it disconnects itself: when it lacks a protocol the server requires, and when the server lacks one a local mod
 * requires. Only while the connection has a session whose profile does not ignore mismatches already.
 */
@Mixin(ModProtocolManager.class)
abstract class ModProtocolManagerMixin {
	@ModifyReturnValue(method = {"getMismatchedVersionsMessage", "getIncompatibleServerMessage"}, at = @At("RETURN"))
	private static Component modlist$hintAtIgnoring(final Component message) {
		ConnectionSession session = SessionManager.current();
		if (session == null || session.profile().ignoreModProtocolMismatches()) {
			return message;
		}
		return message.copy()
				.append(CommonComponents.NEW_LINE)
				.append(CommonComponents.NEW_LINE)
				.append(Component.translatable("message.modlist.protocol_hint").withStyle(ChatFormatting.AQUA));
	}
}
