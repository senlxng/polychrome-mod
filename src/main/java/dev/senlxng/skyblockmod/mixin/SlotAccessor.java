package dev.senlxng.skyblockmod.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Big storage view (0.5.21): moves a slot to where its page is drawn (Slot.x / y are final in 26.2). */
@Mixin(Slot.class)
public interface SlotAccessor {
	@Mutable
	@Accessor("x")
	void polychrome$setX(int x);

	@Mutable
	@Accessor("y")
	void polychrome$setY(int y);
}
