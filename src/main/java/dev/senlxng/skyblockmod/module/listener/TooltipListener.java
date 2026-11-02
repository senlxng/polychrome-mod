package dev.senlxng.skyblockmod.module.listener;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Called while an item tooltip is built. Runs every frame while you hover an item, so keep
 * it cheap: cache your lines and just add them.
 */
public interface TooltipListener {
	void onTooltip(ItemStack stack, List<Component> lines);
}
