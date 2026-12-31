package io.github.callmeiang.megaanim.admin;

import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Mensajes de {@code /megaadmin}. Cada uno se ve en el idioma de quien lo lee; en la consola, y para quien no tenga el
 * mod, en inglés.
 */
final class AdminTexts {

	private static final String KEY = "megaanim.admin.";

	private AdminTexts() {
	}

	/** Un texto del mod, con su versión en inglés por si quien lo lee no lo tiene. */
	static MutableComponent text(String key, Object... arguments) {
		return Component.translatableWithFallback(key, Language.getInstance().getOrDefault(key), arguments);
	}

	/** Un texto de administración, sin el principio de su clave. */
	static MutableComponent admin(String key, Object... arguments) {
		return text(KEY + key, arguments);
	}

	static MutableComponent prefix() {
		return Component.empty().append(Component.literal("✦ ").withStyle(ChatFormatting.LIGHT_PURPLE))
				.append(Component.literal("MegaAnim ").withStyle(ChatFormatting.GOLD))
				.append(Component.literal("» ").withStyle(ChatFormatting.DARK_GRAY));
	}

	/** "Todo", "Cámara", "Todo (Megaevolución)" o "Cámara (Megaevolución)". */
	static MutableComponent target(ViewOption option, AnimationGroup group) {
		MutableComponent what = option == null ? admin("everything") : text(option.nameKey());
		return (group == null ? what : admin("in_section", what, section(group))).withStyle(ChatFormatting.AQUA);
	}

	private static MutableComponent section(AnimationGroup group) {
		return group == null ? admin("general") : text("text.config.megaanim-client.category." + switch (group) {
			case Z_MOVE -> "zMove";
			case OMNI_RING -> "omniRing";
			case BATTLE_END -> "battleEnd";
			default -> group.id();
		});
	}

	/**
	 * El estado de un jugador: si tiene el mod, si tiene acceso y cada interruptor de su menú.
	 *
	 * @param source     quien lo pide: los comandos de cada opción se escriben en su idioma
	 * @param online     el jugador, si está conectado
	 * @param restricted lo que tiene restringido
	 */
	static List<Component> status(CommandSourceStack source, String name, Optional<ServerPlayer> online, Set<ViewSetting> restricted) {
		Optional<PlayerSettings.Report> report = online.flatMap(PlayerSettings::of);
		List<Component> lines = new ArrayList<>();
		// Con el chat cerrado se ven diez líneas: tiene que caber en ellas.
		lines.add(prefix().append(admin("status.title", Component.literal(name).withStyle(ChatFormatting.GOLD)))
				.append(field("status.mod", online.isEmpty() ? admin("status.offline").withStyle(ChatFormatting.GRAY)
				: report.isEmpty() ? admin("status.no_mod").withStyle(ChatFormatting.RED)
				: admin("status.installed", report.get().version()).withStyle(ChatFormatting.GREEN))));
		boolean none = ViewSetting.restricts(restricted, ViewOption.ANIMATIONS, null);
		lines.add(field("status.access", restricted.isEmpty() ? admin("status.access.full").withStyle(ChatFormatting.GREEN)
				: none ? admin("status.access.none").withStyle(ChatFormatting.RED)
				: admin("status.access.partial").withStyle(ChatFormatting.YELLOW)));

		if (report.isPresent()) {
			lines.add(row(source, name, null, report, restricted));
		} else if (restricted.isEmpty()) {
			return lines; // no se sabe nada más de sus ajustes
		}
		for (AnimationGroup group : ViewSetting.SECTIONS) {
			if (report.isPresent() || restricted.stream().anyMatch(setting -> setting.group() == group)) {
				lines.add(row(source, name, group, report, restricted));
			}
		}
		lines.add(Component.literal("  ").append(admin("status.legend", mark(State.ON), mark(State.OFF), mark(State.BLOCKED))
				.withStyle(ChatFormatting.DARK_GRAY)));
		return lines;
	}

	/** Quién tiene algo restringido y qué. */
	static List<Component> list(CommandSourceStack source, List<Restrictions.Entry> players) {
		List<Component> lines = new ArrayList<>();
		if (players.isEmpty()) {
			lines.add(prefix().append(admin("list.empty").withStyle(ChatFormatting.GRAY)));
			return lines;
		}
		lines.add(prefix().append(admin("list.title", players.size())));
		players.stream().sorted(Comparator.comparing(Restrictions.Entry::name)).forEach(player -> {
			boolean none = ViewSetting.restricts(player.blocked(), ViewOption.ANIMATIONS, null);
			lines.add(Component.literal("  » ").withStyle(ChatFormatting.LIGHT_PURPLE)
					.append(clickable(Component.literal(player.name()).withStyle(ChatFormatting.AQUA),
							command(source, AdminCommand.STATUS) + " " + player.name(), ClickEvent.Action.RUN_COMMAND, admin("list.hover")))
					.append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
					.append(none ? admin("status.access.none").withStyle(ChatFormatting.RED)
							: admin("status.access.partial").withStyle(ChatFormatting.YELLOW)));
		});
		return lines;
	}

	private static MutableComponent field(String key, Component value) {
		return Component.literal("  ").append(admin(key).withStyle(ChatFormatting.GRAY)).append(Component.literal(" ")).append(value);
	}

	/** "Megaevolución: ✔ Animaciones  ✘ Cámara  ⊘ Efectos"; al pulsar en uno se escribe el comando que lo cambia. */
	private static MutableComponent row(CommandSourceStack source, String name, AnimationGroup group, Optional<PlayerSettings.Report> report,
										Set<ViewSetting> restricted) {
		MutableComponent row = Component.literal("  ").append(section(group).withStyle(ChatFormatting.WHITE))
				.append(Component.literal(":").withStyle(ChatFormatting.DARK_GRAY));
		for (ViewOption option : ViewOption.values()) {
			State state = ViewSetting.restricts(restricted, option, group) ? State.BLOCKED
					: report.isEmpty() ? State.UNKNOWN
					: report.get().off().contains(new ViewSetting(option, group)) ? State.OFF : State.ON;
			// Apagado en general, da igual lo que diga el apartado.
			boolean overridden = state == State.ON && report.get().off().contains(new ViewSetting(option, null));
			MutableComponent badge = Component.empty().append(mark(state)).append(Component.literal(" ")).append(text(option.nameKey()))
					.withStyle(overridden ? ChatFormatting.DARK_GRAY : state.color);
			String command = command(source, state.fix) + " " + name + " " + AdminCommandNames.localized(source, option.id())
					+ (group == null ? "" : " " + AdminCommandNames.localized(source, group.id()));
			Component hover = Component.literal(command).withStyle(ChatFormatting.AQUA);
			if (overridden) {
				hover = admin("status.overridden").withStyle(ChatFormatting.YELLOW).append("\n").append(hover);
			}
			row.append(Component.literal("  ")).append(clickable(badge, command, ClickEvent.Action.SUGGEST_COMMAND, hover));
		}
		return row;
	}

	private static String command(CommandSourceStack source, String subcommand) {
		return "/" + AdminCommand.ROOT + " " + AdminCommandNames.localized(source, subcommand);
	}

	private static MutableComponent clickable(MutableComponent text, String command, ClickEvent.Action action, Component hover) {
		return text.withStyle(style -> style.withClickEvent(new ClickEvent(action, command))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)));
	}

	private static MutableComponent mark(State state) {
		return Component.literal(state.mark).withStyle(state.color);
	}

	private enum State {
		ON("✔", ChatFormatting.GREEN, "disable"),
		OFF("✘", ChatFormatting.RED, "enable"),
		BLOCKED("⊘", ChatFormatting.GOLD, "allow"),
		UNKNOWN("?", ChatFormatting.GRAY, "restrict");

		private final String mark;
		private final ChatFormatting color;
		/** Subcomando que se ofrece al pulsar. */
		private final String fix;

		State(String mark, ChatFormatting color, String fix) {
			this.mark = mark;
			this.color = color;
			this.fix = fix;
		}
	}
}
