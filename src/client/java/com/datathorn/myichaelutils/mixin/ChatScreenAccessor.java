package com.datathorn.myichaelutils.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatScreen.class)
public interface ChatScreenAccessor {
	@Accessor("displayMode")
	ChatComponent.DisplayMode myichaelutils$getDisplayMode();
}
