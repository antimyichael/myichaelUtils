package com.datathorn.myichaelutils.mixin;

import com.datathorn.myichaelutils.VanityNames;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void myichaelutils$applyVanity(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		Component original = cir.getReturnValue();
		Component updated = VanityNames.apply(original);
		if (updated != original) {
			cir.setReturnValue(updated);
		}
	}
}
