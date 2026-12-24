package com.datathorn.myichaelutils;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class VanityNames {
	private VanityNames() {
	}

	public static Component apply(Component component) {
		if (component == null || !ModConfig.INSTANCE.vanityEnabled) {
			return component;
		}
		VanityFormats.CompiledAliases aliases = ModConfig.compiledVanity;
		if (aliases.isEmpty()) {
			return component;
		}
		return rewrite(component, aliases);
	}

	public static MutableComponent formatAlias(String alias, Style baseStyle) {
		List<VanityFormats.StyledSpan> spans = VanityFormats.parseFormatted(alias);
		if (spans.isEmpty()) {
			return Component.literal(alias).withStyle(baseStyle);
		}
		if (spans.size() == 1 && spans.get(0).style().isPlainInherit()) {
			return Component.literal(spans.get(0).text()).withStyle(baseStyle);
		}
		MutableComponent root = Component.empty();
		for (VanityFormats.StyledSpan span : spans) {
			Style spanStyle = toMinecraftStyle(span.style(), baseStyle);
			root.append(Component.literal(span.text()).withStyle(spanStyle));
		}
		return root;
	}

	private static Style toMinecraftStyle(VanityFormats.TextStyle parsed, Style baseStyle) {
		if (parsed.isPlainInherit()) {
			return baseStyle;
		}
		Style style = parsed.reset()
			? baseStyle.withColor((TextColor) null).withBold(false).withItalic(false).withUnderlined(false).withStrikethrough(false).withObfuscated(false)
			: baseStyle;
		if (parsed.color() != null) {
			ChatFormatting color = ChatFormatting.getByCode(parsed.color());
			if (color != null) {
				style = style.withColor(color);
			}
		}
		if (parsed.bold()) {
			style = style.withBold(true);
		}
		if (parsed.italic()) {
			style = style.withItalic(true);
		}
		if (parsed.underlined()) {
			style = style.withUnderlined(true);
		}
		if (parsed.strikethrough()) {
			style = style.withStrikethrough(true);
		}
		if (parsed.obfuscated()) {
			style = style.withObfuscated(true);
		}
		return style;
	}

	private static Component rewrite(Component component, VanityFormats.CompiledAliases aliases) {
		ComponentContents contents = component.getContents();
		Style style = component.getStyle();
		List<Component> siblings = component.getSiblings();

		Component newSelf = null;
		if (contents instanceof PlainTextContents plain) {
			String text = plain.text();
			List<VanityFormats.MatchPart> parts = aliases.split(text);
			if (!parts.isEmpty()) {
				MutableComponent rebuilt = Component.empty();
				for (VanityFormats.MatchPart part : parts) {
					if (part.isAlias()) {
						rebuilt.append(formatAlias(part.aliasValue(), style));
					} else {
						rebuilt.append(Component.literal(part.text()).withStyle(style));
					}
				}
				newSelf = rebuilt;
			}
		} else if (contents instanceof TranslatableContents translatable) {
			Object[] args = translatable.getArgs();
			Object[] newArgs = null;
			for (int i = 0; i < args.length; i++) {
				Object arg = args[i];
				if (arg instanceof Component argComp) {
					Component rewritten = rewrite(argComp, aliases);
					if (rewritten != argComp) {
						if (newArgs == null) {
							newArgs = args.clone();
						}
						newArgs[i] = rewritten;
					}
				} else if (arg instanceof String argStr) {
					List<VanityFormats.MatchPart> parts = aliases.split(argStr);
					if (!parts.isEmpty()) {
						if (newArgs == null) {
							newArgs = args.clone();
						}
						MutableComponent rebuilt = Component.empty();
						for (VanityFormats.MatchPart part : parts) {
							if (part.isAlias()) {
								rebuilt.append(formatAlias(part.aliasValue(), Style.EMPTY));
							} else {
								rebuilt.append(Component.literal(part.text()));
							}
						}
						newArgs[i] = rebuilt;
					}
				}
			}
			if (newArgs != null) {
				newSelf = MutableComponent.create(new TranslatableContents(translatable.getKey(), translatable.getFallback(), newArgs)).withStyle(style);
			}
		}

		boolean siblingsChanged = false;
		Component[] newSiblings = null;
		for (int i = 0; i < siblings.size(); i++) {
			Component child = siblings.get(i);
			Component rewritten = rewrite(child, aliases);
			if (rewritten != child) {
				if (newSiblings == null) {
					newSiblings = siblings.toArray(new Component[0]);
				}
				newSiblings[i] = rewritten;
				siblingsChanged = true;
			}
		}

		if (newSelf == null && !siblingsChanged) {
			return component;
		}
		MutableComponent result = newSelf != null
			? newSelf.copy()
			: component.plainCopy().withStyle(style);
		if (siblingsChanged) {
			for (Component child : newSiblings) {
				result.append(child);
			}
		} else {
			for (Component child : siblings) {
				result.append(child);
			}
		}
		return result;
	}
}
