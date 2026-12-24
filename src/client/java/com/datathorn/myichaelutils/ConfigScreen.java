package com.datathorn.myichaelutils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends Screen {
	private static final List<String> CHOICES = List.of("24h", "24h_seconds", "12h", "12h_ampm", "custom");
	private static final int TEXT_OK = 0xFFE0E0E0;
	private static final int TEXT_INVALID = 0xFFFF5555;

	private final Screen parent;
	private boolean timestamps;
	private String choice;
	private String pattern;

	private EditBox patternBox;
	private StringWidget preview;
	private Button done;

	public ConfigScreen(Screen parent) {
		super(Component.translatable("myichaelutils.config.title"));
		this.parent = parent;
		this.timestamps = ModConfig.INSTANCE.timestamps;
		String format = ModConfig.INSTANCE.format;
		if (CHOICES.contains(format) && !"custom".equals(format)) {
			this.choice = format;
			this.pattern = "";
		} else {
			this.choice = "custom";
			this.pattern = "custom".equals(format) ? "" : format;
		}
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 100;
		int y = this.height / 4;
		int title = this.font.width(this.title);
		this.addRenderableWidget(new StringWidget(this.width / 2 - title / 2, 20, title, this.font.lineHeight, this.title, this.font));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.timestamps)
			.create(x, y, 200, 20, Component.translatable("myichaelutils.config.timestamps"), (button, value) -> {
				this.timestamps = value;
			}));

		this.addRenderableWidget(CycleButton.builder((String value) -> Component.translatable("myichaelutils.config.format." + value), this.choice)
			.withValues(CHOICES)
			.create(x, y + 24, 200, 20, Component.translatable("myichaelutils.config.format"), (button, value) -> {
				this.choice = value;
				this.refresh();
			}));

		this.patternBox = new EditBox(this.font, x, y + 48, 200, 20, Component.translatable("myichaelutils.config.pattern"));
		this.patternBox.setMaxLength(64);
		this.patternBox.setHint(Component.translatable("myichaelutils.config.pattern.hint"));
		this.patternBox.setValue(this.pattern);
		this.pattern = this.patternBox.getValue();
		this.patternBox.setResponder(value -> {
			this.pattern = value;
			this.refresh();
		});
		this.addRenderableWidget(this.patternBox);

		this.preview = this.addRenderableWidget(new StringWidget(x, y + 72, 200, this.font.lineHeight, Component.empty(), this.font));

		this.addRenderableWidget(Button.builder(Component.translatable("myichaelutils.config.vanity_button"), button ->
			this.minecraft.gui.setScreen(new VanityNamesScreen(this)))
			.bounds(x, y + 92, 200, 20).build());

		this.done = this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			ModConfig.apply(this.timestamps, this.currentFormat());
			this.onClose();
		}).bounds(x, y + 116, 98, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
			.bounds(x + 102, y + 116, 98, 20).build());

		this.refresh();
	}

	private String currentFormat() {
		return "custom".equals(this.choice) ? this.pattern : this.choice;
	}

	private void refresh() {
		this.patternBox.setVisible("custom".equals(this.choice));
		try {
			DateTimeFormatter formatter = TimeFormats.resolve(this.currentFormat());
			this.preview.setMessage(Component.translatable("myichaelutils.config.preview",
				TimeFormats.stamp(LocalTime.now(), formatter) + "<Steve> Hello"));
			this.patternBox.setTextColor(TEXT_OK);
			this.done.active = true;
		} catch (IllegalArgumentException e) {
			this.preview.setMessage(Component.translatable("myichaelutils.config.invalid").withStyle(ChatFormatting.RED));
			this.patternBox.setTextColor(TEXT_INVALID);
			this.done.active = false;
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
