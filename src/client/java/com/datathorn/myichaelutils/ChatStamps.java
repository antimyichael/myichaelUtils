package com.datathorn.myichaelutils;

import com.datathorn.myichaelutils.mixin.ChatComponentAccessor;
import com.datathorn.myichaelutils.mixin.ChatScreenAccessor;
import com.google.common.collect.MapMaker;
import java.time.LocalTime;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import org.joml.Matrix3x2f;

public final class ChatStamps {
	public record Stamp(Component original, LocalTime time) {}

	// Weak keys compare by identity, and entries clear when vanilla drops the message.
	private static final Map<Component, Stamp> STAMPS = new MapMaker().weakKeys().makeMap();

	private ChatStamps() {
	}

	public static Component stampIncoming(Component original) {
		LocalTime time = LocalTime.now();
		Component shown = ModConfig.INSTANCE.timestamps
				? Component.empty().append(Component.literal(TimeFormats.stamp(time, ModConfig.formatter)).withStyle(ChatFormatting.GRAY)).append(original)
				: original;
		STAMPS.put(shown, new Stamp(original, time));
		return shown;
	}

	public static Stamp get(Component shown) {
		return STAMPS.get(shown);
	}

	// The message under the cursor, or null if the cursor is not on a chat line.
	public static GuiMessage messageAt(ChatScreen screen, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		ChatComponent chat = mc.gui.hud.getChat();
		LineFinder finder = new LineFinder(mc.font, mouseX, mouseY);
		chat.captureClickableText(finder, mc.getWindow().getGuiScaledHeight(), mc.gui.hud.getGuiTicks(), ((ChatScreenAccessor) screen).myichaelutils$getDisplayMode());
		if (finder.found == null) {
			return null;
		}
		for (GuiMessage.Line line : ((ChatComponentAccessor) chat).myichaelutils$getTrimmedMessages()) {
			if (line.content() == finder.found) {
				return line.parent();
			}
		}
		return null;
	}

	// getPlainText drops legacy § codes the same way the font renderer does; getString() would keep them.
	public static String copyText(GuiMessage message, boolean withStamp) {
		Stamp stamp = get(message.content());
		if (stamp == null) {
			return StringDecomposer.getPlainText(message.content());
		}
		String plain = StringDecomposer.getPlainText(stamp.original());
		return withStamp ? TimeFormats.stamp(stamp.time(), ModConfig.formatter) + plain : plain;
	}

	// Copy of vanilla's ClickableStyleFinder, without the click/insertion filter: it records the line under the cursor.
	private static final class LineFinder implements ActiveTextCollector {
		private final Font font;
		private final int testX;
		private final int testY;
		private ActiveTextCollector.Parameters defaultParameters = new ActiveTextCollector.Parameters(new Matrix3x2f());
		private FormattedCharSequence found;

		LineFinder(Font font, int testX, int testY) {
			this.font = font;
			this.testX = testX;
			this.testY = testY;
		}

		@Override
		public ActiveTextCollector.Parameters defaultParameters() {
			return this.defaultParameters;
		}

		@Override
		public void defaultParameters(ActiveTextCollector.Parameters newParameters) {
			this.defaultParameters = newParameters;
		}

		@Override
		public void accept(TextAlignment alignment, int anchorX, int y, ActiveTextCollector.Parameters parameters, FormattedCharSequence text) {
			int leftX = alignment.calculateLeft(anchorX, this.font, text);
			GuiTextRenderState renderState = new GuiTextRenderState(
					this.font, text, parameters.pose(), leftX, y, ARGB.white(parameters.opacity()), 0, true, true, parameters.scissor());
			ActiveTextCollector.findElementUnderCursor(renderState, this.testX, this.testY, style -> this.found = text);
		}

		@Override
		public void acceptScrolling(Component message, int centerX, int left, int right, int top, int bottom, ActiveTextCollector.Parameters parameters) {
		}
	}
}
