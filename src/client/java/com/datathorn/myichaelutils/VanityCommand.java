package com.datathorn.myichaelutils;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public final class VanityCommand {
	private VanityCommand() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommands.literal("vanity")
				.then(ClientCommands.literal("set")
					.then(ClientCommands.argument("username", StringArgumentType.word())
						.suggests((ctx, builder) -> suggestOnlinePlayers(ctx.getSource(), builder))
						.then(ClientCommands.argument("alias", StringArgumentType.greedyString())
							.executes(ctx -> {
								String username = StringArgumentType.getString(ctx, "username");
								String alias = StringArgumentType.getString(ctx, "alias").trim();
								if (alias.isEmpty()) {
									return 0;
								}
								ModConfig.setVanityAlias(username, alias);
								Component preview = VanityNames.formatAlias(alias, Style.EMPTY);
								ctx.getSource().sendFeedback(Component.translatable("myichaelutils.vanity.cmd.set",
									Component.literal(username).withStyle(ChatFormatting.YELLOW), preview));
								return 1;
							}))))
				.then(ClientCommands.literal("remove")
					.then(ClientCommands.argument("username", StringArgumentType.word())
						.suggests((ctx, builder) -> suggestConfiguredNames(builder))
						.executes(ctx -> {
							String username = StringArgumentType.getString(ctx, "username");
							String removed = ModConfig.removeVanityAlias(username);
							if (removed != null) {
								ctx.getSource().sendFeedback(Component.translatable("myichaelutils.vanity.cmd.removed",
									Component.literal(removed).withStyle(ChatFormatting.YELLOW)));
								return 1;
							}
							ctx.getSource().sendError(Component.translatable("myichaelutils.vanity.cmd.not_found", username));
							return 0;
						})))
				.then(ClientCommands.literal("list")
					.executes(ctx -> {
						Map<String, String> names = ModConfig.INSTANCE.vanityNames;
						if (names.isEmpty()) {
							ctx.getSource().sendFeedback(Component.translatable("myichaelutils.vanity.cmd.list_empty").withStyle(ChatFormatting.GRAY));
							return 1;
						}
						ctx.getSource().sendFeedback(Component.translatable("myichaelutils.vanity.cmd.list_header", names.size()).withStyle(ChatFormatting.GOLD));
						for (Map.Entry<String, String> entry : names.entrySet()) {
							Component line = Component.literal(" - ").withStyle(ChatFormatting.GRAY)
								.append(Component.literal(entry.getKey()).withStyle(ChatFormatting.YELLOW))
								.append(Component.literal(" \u2192 ").withStyle(ChatFormatting.GRAY))
								.append(VanityNames.formatAlias(entry.getValue(), Style.EMPTY));
							ctx.getSource().sendFeedback(line);
						}
						return 1;
					}))
				.then(ClientCommands.literal("clear")
					.executes(ctx -> {
						int count = ModConfig.clearVanityAliases();
						ctx.getSource().sendFeedback(Component.translatable("myichaelutils.vanity.cmd.cleared", count));
						return 1;
					}))
				.then(ClientCommands.literal("toggle")
					.executes(ctx -> setEnabled(ctx.getSource(), !ModConfig.INSTANCE.vanityEnabled))
					.then(ClientCommands.literal("on").executes(ctx -> setEnabled(ctx.getSource(), true)))
					.then(ClientCommands.literal("off").executes(ctx -> setEnabled(ctx.getSource(), false))))));
	}

	private static int setEnabled(FabricClientCommandSource source, boolean enabled) {
		ModConfig.setVanityEnabled(enabled);
		source.sendFeedback(Component.translatable(enabled ? "myichaelutils.vanity.cmd.toggled_on" : "myichaelutils.vanity.cmd.toggled_off"));
		return 1;
	}

	private static CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestOnlinePlayers(
		FabricClientCommandSource source, SuggestionsBuilder builder) {
		String remaining = builder.getRemainingLowerCase();
		if (source.getClient().getConnection() != null) {
			for (PlayerInfo info : source.getClient().getConnection().getListedOnlinePlayers()) {
				String name = info.getProfile().name();
				if (name.toLowerCase(java.util.Locale.ROOT).startsWith(remaining)) {
					builder.suggest(name);
				}
			}
		}
		return builder.buildFuture();
	}

	private static CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestConfiguredNames(SuggestionsBuilder builder) {
		String remaining = builder.getRemainingLowerCase();
		for (String name : ModConfig.INSTANCE.vanityNames.keySet()) {
			if (name.toLowerCase(java.util.Locale.ROOT).startsWith(remaining)) {
				builder.suggest(name);
			}
		}
		return builder.buildFuture();
	}
}
