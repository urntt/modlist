package com.urntt.modlist.gametest.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads a widget's tooltip, which has no public getter.
 */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
	@Accessor("tooltip")
	WidgetTooltipHolder modlistGametest$tooltip();
}
