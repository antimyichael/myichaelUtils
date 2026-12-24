package com.datathorn.myichaelutils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public class VanityNamesScreen extends Screen {
	private static final int ROWS_PER_PAGE = 5;

	private final Screen parent;
	private boolean enabled;
	private final Map<String, String> entries = new LinkedHashMap<>();
	private String usernameInput = "";
	private String aliasInput = "";
	private int page;

	private EditBox usernameBox;
	private EditBox aliasBox;
	private Button addButton;
	private StringWidget preview;

	public VanityNamesScreen(Screen parent) {
		super(Component.translatable("myichaelutils.vanity.title"));
		this.parent = parent;
		this.enabled = ModConfig.INSTANCE.vanityEnabled;
		this.entries.putAll(ModConfig.INSTANCE.vanityNames);
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int rowWidth = 280;
		int left = centerX - rowWidth / 2;
		int y = 20;

		int titleWidth = this.font.width(this.title);
		this.addRenderableWidget(new StringWidget(centerX - titleWidth / 2, y, titleWidth, this.font.lineHeight, this.title, this.font));
		y += 18;

		this.addRenderableWidget(CycleButton.onOffBuilder(this.enabled)
			.create(left, y, rowWidth, 20, Component.translatable("myichaelutils.vanity.enabled"), (button, value) -> this.enabled = value));
		y += 26;

		int userWidth = 100;
		int addWidth = 60;
		int aliasWidth = rowWidth - userWidth - addWidth - 8;

		this.usernameBox = new EditBox(this.font, left, y, userWidth, 20, Component.translatable("myichaelutils.vanity.username.hint"));
		this.usernameBox.setMaxLength(16);
		this.usernameBox.setHint(Component.translatable("myichaelutils.vanity.username.hint"));
		this.usernameBox.setValue(this.usernameInput);
		this.usernameBox.setResponder(value -> {
			this.usernameInput = value;
			this.refreshInputState();
		});
		this.addRenderableWidget(this.usernameBox);

		this.aliasBox = new EditBox(this.font, left + userWidth + 4, y, aliasWidth, 20, Component.translatable("myichaelutils.vanity.alias.hint"));
		this.aliasBox.setMaxLength(64);
		this.aliasBox.setHint(Component.translatable("myichaelutils.vanity.alias.hint"));
		this.aliasBox.setValue(this.aliasInput);
		this.aliasBox.setResponder(value -> {
			this.aliasInput = value;
			this.refreshInputState();
		});
		this.addRenderableWidget(this.aliasBox);

		this.addButton = this.addRenderableWidget(Button.builder(Component.translatable("myichaelutils.vanity.add"), button -> {
			String user = this.usernameInput.trim();
			String alias = this.aliasInput.trim();
			if (!user.isEmpty() && !alias.isEmpty()) {
				removeIgnoreCase(this.entries, user);
				this.entries.put(user, alias);
				this.usernameInput = "";
				this.aliasInput = "";
				this.rebuildWidgets();
			}
		}).bounds(left + rowWidth - addWidth, y, addWidth, 20).build());
		y += 24;

		this.preview = this.addRenderableWidget(new StringWidget(left, y, rowWidth, this.font.lineHeight, Component.empty(), this.font));
		y += 16;

		List<Map.Entry<String, String>> list = new ArrayList<>(this.entries.entrySet());
		int totalPages = Math.max(1, (list.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
		if (this.page >= totalPages) {
			this.page = totalPages - 1;
		}
		if (list.isEmpty()) {
			Component empty = Component.translatable("myichaelutils.vanity.empty").withStyle(ChatFormatting.GRAY);
			int emptyWidth = this.font.width(empty);
			this.addRenderableWidget(new StringWidget(centerX - emptyWidth / 2, y + 20, emptyWidth, this.font.lineHeight, empty, this.font));
		} else {
			int start = this.page * ROWS_PER_PAGE;
			int end = Math.min(list.size(), start + ROWS_PER_PAGE);
			for (int i = start; i < end; i++) {
				Map.Entry<String, String> entry = list.get(i);
				int rowY = y + (i - start) * 22;
				String key = entry.getKey();
				String val = entry.getValue();

				Component label = Component.literal(key).withStyle(ChatFormatting.YELLOW)
					.append(Component.literal(" \u2192 ").withStyle(ChatFormatting.GRAY))
					.append(VanityNames.formatAlias(val, Style.EMPTY));
				this.addRenderableWidget(Button.builder(label, button -> {
					this.usernameInput = key;
					this.aliasInput = val;
					this.rebuildWidgets();
				}).bounds(left, rowY, rowWidth - 24, 20).build());

				this.addRenderableWidget(Button.builder(Component.translatable("myichaelutils.vanity.remove").withStyle(ChatFormatting.RED), button -> {
					this.entries.remove(key);
					this.rebuildWidgets();
				}).bounds(left + rowWidth - 20, rowY, 20, 20).build());
			}
		}

		int footerY = this.height - 52;
		if (totalPages > 1) {
			Button prev = this.addRenderableWidget(Button.builder(Component.literal("<"), button -> {
				this.page = Math.max(0, this.page - 1);
				this.rebuildWidgets();
			}).bounds(centerX - 60, footerY, 20, 20).build());
			prev.active = this.page > 0;

			Component pageLabel = Component.translatable("myichaelutils.vanity.page", this.page + 1, totalPages);
			int pageWidth = this.font.width(pageLabel);
			this.addRenderableWidget(new StringWidget(centerX - pageWidth / 2, footerY + 6, pageWidth, this.font.lineHeight, pageLabel, this.font));

			Button next = this.addRenderableWidget(Button.builder(Component.literal(">"), button -> {
				this.page = Math.min(totalPages - 1, this.page + 1);
				this.rebuildWidgets();
			}).bounds(centerX + 40, footerY, 20, 20).build());
			next.active = this.page < totalPages - 1;
		}

		int doneY = this.height - 28;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			ModConfig.applyVanity(this.enabled, this.entries);
			this.onClose();
		}).bounds(centerX - 102, doneY, 100, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
			.bounds(centerX + 2, doneY, 100, 20).build());

		this.refreshInputState();
	}

	private void refreshInputState() {
		String user = this.usernameInput.trim();
		String alias = this.aliasInput.trim();
		this.addButton.active = !user.isEmpty() && !alias.isEmpty();
		if (alias.isEmpty()) {
			this.preview.setMessage(Component.empty());
		} else {
			this.preview.setMessage(Component.translatable("myichaelutils.vanity.preview", VanityNames.formatAlias(alias, Style.EMPTY)));
		}
	}

	private static void removeIgnoreCase(Map<String, String> map, String target) {
		String lower = target.toLowerCase(Locale.ROOT);
		map.keySet().removeIf(k -> k.toLowerCase(Locale.ROOT).equals(lower));
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
