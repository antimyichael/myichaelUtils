package com.datathorn.myichaelutils;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

public class MyichaelUtilsClient implements net.fabricmc.api.ClientModInitializer {
	// Read reflectively: javac inlines the constant, and 26.3 renumbered the buttons (right = 1 on 26.2, 3 on 26.3).
	private static final int MOUSE_BUTTON_RIGHT = readRightButton();
	private static final SystemToast.SystemToastId COPY_TOAST = new SystemToast.SystemToastId();

	private static int readRightButton() {
		try {
			return InputConstants.class.getField("MOUSE_BUTTON_RIGHT").getInt(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot read InputConstants.MOUSE_BUTTON_RIGHT", e);
		}
	}

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof ChatScreen chatScreen) {
				ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
					if (event.button() != MOUSE_BUTTON_RIGHT) {
						return true;
					}
					GuiMessage message = ChatStamps.messageAt(chatScreen, (int) event.x(), (int) event.y());
					if (message == null) {
						return true;
					}
					client.keyboardHandler.setClipboard(ChatStamps.copyText(message, event.hasShiftDown()));
					SystemToast.addOrUpdate(client.gui.toastManager(), COPY_TOAST,
						Component.translatable(event.hasShiftDown() ? "myichaelutils.toast.copied_with_timestamp" : "myichaelutils.toast.copied"), null);
					return false;
				});
			}
		});
	}
}
