package io.github.callmeiang.megaanim.admin;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * {@code /megaadmin}: para que los operadores de un servidor ayuden a los jugadores con el mod, o se lo quiten.
 *
 * <ul>
 *   <li>{@code estado <jugador>}: si tiene el mod, si tiene acceso y qué tiene encendido y apagado.</li>
 *   <li>{@code activar|desactivar <jugadores> [opción] [apartado]}: cambia sus ajustes, como si lo hicieran en su menú. Lo
 *       pueden volver a cambiar.</li>
 *   <li>{@code restringir|permitir <jugadores> [opción] [apartado]}: se lo quita o se lo devuelve ({@link Restrictions});
 *       mientras, no lo pueden encender. Vale para jugadores desconectados.</li>
 *   <li>{@code lista}: quién tiene algo restringido.</li>
 * </ul>
 *
 * <p>Sin opción, es todo; sin apartado, todos. Solo existe en servidores y en mundos abiertos en LAN. No puede colgar de
 * {@code /megaanim}, que es del cliente: Fabric juntaría las dos raíces y las del cliente se perderían del
 * autocompletado (ver {@code TestAnimationHandler}).</p>
 *
 * <p>Los nombres están traducidos ({@link AdminCommandNames}); aquí se nombran en español.</p>
 */
public final class AdminCommand {

	static final String ROOT = "megaadmin";
	static final String STATUS = "status";
	private static final String LIST = "list";
	private static final String ALL = "all";
	private static final String PLAYERS = "players";

	private enum Action {
		ENABLE,
		DISABLE,
		RESTRICT,
		ALLOW;

		private String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** Cambia los ajustes del jugador, que tiene que estar conectado; si no, sus restricciones. */
		private boolean changesSettings() {
			return this == ENABLE || this == DISABLE;
		}
	}

	private AdminCommand() {
	}

	public static void register() {
		AdminCommandNames.load();
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(ROOT).requires(source ->
					source.hasPermission(Commands.LEVEL_GAMEMASTERS) && isMultiplayer(source.getServer()));
			List<String> ids = new ArrayList<>(List.of(STATUS, LIST));
			for (Action action : Action.values()) {
				ids.add(action.id());
			}
			words(root, ids, (node, id) -> {
				switch (id) {
					case STATUS -> node.then(Commands.argument(PLAYERS, GameProfileArgument.gameProfile())
							.executes(AdminCommand::status));
					case LIST -> node.executes(AdminCommand::list);
					default -> node.then(players(Action.valueOf(id.toUpperCase(Locale.ROOT))));
				}
			});
			dispatcher.register(root);
		});
	}

	/** {@code <jugadores> [opción] [apartado]} */
	private static RequiredArgumentBuilder<CommandSourceStack, ?> players(Action action) {
		RequiredArgumentBuilder<CommandSourceStack, ?> players = action.changesSettings()
				? Commands.argument(PLAYERS, EntityArgument.players())
				: Commands.argument(PLAYERS, GameProfileArgument.gameProfile());
		players.executes(context -> run(context, action, null, null));

		Map<String, ViewOption> options = new LinkedHashMap<>();
		options.put(ALL, null);
		for (ViewOption option : ViewOption.values()) {
			options.put(option.id(), option);
		}
		words(players, List.copyOf(options.keySet()), (node, optionId) -> {
			ViewOption option = options.get(optionId);
			node.executes(context -> run(context, action, option, null));
			words(node, ViewSetting.SECTIONS.stream().map(AnimationGroup::id).toList(), (section, groupId) ->
					section.executes(context -> run(context, action, option, AnimationGroup.byId(groupId))));
		});
		return players;
	}

	private static boolean isMultiplayer(MinecraftServer server) {
		return server.isDedicatedServer() || server.isPublished();
	}

	/**
	 * Cuelga de {@code parent} esos subcomandos, con su nombre en cada idioma.
	 *
	 * @param fill pone lo que va dentro de cada uno, según su id
	 */
	private static void words(ArgumentBuilder<CommandSourceStack, ?> parent, List<String> ids,
							  BiConsumer<LiteralArgumentBuilder<CommandSourceStack>, String> fill) {
		AdminCommandNames.words(ids).forEach((name, word) -> {
			LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal(name)
					.requires(source -> word.offeredTo(source, name));
			fill.accept(node, word.id());
			parent.then(node);
		});
	}

	private static int run(CommandContext<CommandSourceStack> context, Action action, ViewOption option, AnimationGroup group)
			throws CommandSyntaxException {
		int changed = 0;
		if (action.changesSettings()) {
			for (ServerPlayer player : EntityArgument.getPlayers(context, PLAYERS)) {
				changed += changeSettings(context.getSource(), player, action, option, group) ? 1 : 0;
			}
		} else {
			for (GameProfile player : GameProfileArgument.getGameProfiles(context, PLAYERS)) {
				changed += changeAccess(context.getSource(), player, action, option, group) ? 1 : 0;
			}
		}
		return changed;
	}

	private static List<ViewOption> options(ViewOption option) {
		return option == null ? List.of(ViewOption.values()) : List.of(option);
	}

	private static boolean changeSettings(CommandSourceStack source, ServerPlayer player, Action action, ViewOption option,
										  AnimationGroup group) {
		Optional<PlayerSettings.Report> report = PlayerSettings.of(player);
		if (report.isEmpty()) {
			source.sendFailure(AdminTexts.admin("no_mod", player.getName()));
			return false;
		}
		boolean enable = action == Action.ENABLE;
		Set<ViewSetting> settings = new HashSet<>();
		for (ViewOption each : options(option)) {
			settings.add(new ViewSetting(each, group));
			// Encender algo en general sirve de poco si está apagado en los apartados.
			if (enable && group == null) {
				ViewSetting.SECTIONS.forEach(section -> settings.add(new ViewSetting(each, section)));
			}
		}
		PlayerSettings.change(player, settings, enable);

		Component what = AdminTexts.target(option, group);
		source.sendSuccess(() -> AdminTexts.prefix().append(AdminTexts.admin(enable ? "enabled" : "disabled", player.getName(), what)), true);
		notify(player, enable ? "notice.enabled" : "notice.disabled", what);
		if (enable) {
			warn(source, player, option, group, report.get());
		}
		return true;
	}

	/** Avisa si lo que se acaba de encender no se va a ver: está restringido, o apagado en general. */
	private static void warn(CommandSourceStack source, ServerPlayer player, ViewOption option, AnimationGroup group,
							 PlayerSettings.Report report) {
		Set<ViewSetting> restricted = Restrictions.of(player);
		if (options(option).stream().anyMatch(each -> restricted.stream()
				.anyMatch(setting -> setting.option() == each && (group == null || setting.group() == group)))) {
			source.sendSystemMessage(AdminTexts.admin("warn.restricted").withStyle(ChatFormatting.YELLOW));
		}
		if (group != null && options(option).stream().anyMatch(each -> report.off().contains(new ViewSetting(each, null)))) {
			source.sendSystemMessage(AdminTexts.admin("warn.general_off").withStyle(ChatFormatting.YELLOW));
		}
	}

	private static boolean changeAccess(CommandSourceStack source, GameProfile player, Action action, ViewOption option,
										AnimationGroup group) {
		MinecraftServer server = source.getServer();
		boolean restrict = action == Action.RESTRICT;
		if (restrict && Restrictions.isOwner(server, player)) {
			source.sendFailure(AdminTexts.admin("owner"));
			return false;
		}
		Component what = AdminTexts.target(option, group);
		if (!Restrictions.of(server).change(player, options(option), group, restrict)) {
			source.sendFailure(AdminTexts.admin(restrict ? "already_restricted" : "already_allowed", player.getName(), what));
			return false;
		}
		source.sendSuccess(() -> AdminTexts.prefix()
				.append(AdminTexts.admin(restrict ? "restricted" : "allowed", player.getName(), what)), true);
		ServerPlayer online = server.getPlayerList().getPlayer(player.getId());
		if (online != null) {
			PlayerSettings.sendRestrictions(online);
			MegaAnimNetworking.stopIfBlocked(online);
			notify(online, restrict ? "notice.restricted" : "notice.allowed", what);
		}
		return true;
	}

	private static void notify(ServerPlayer player, String key, Component what) {
		player.sendSystemMessage(AdminTexts.prefix().append(AdminTexts.admin(key, what)));
	}

	private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		MinecraftServer server = context.getSource().getServer();
		for (GameProfile player : GameProfileArgument.getGameProfiles(context, PLAYERS)) {
			Optional<ServerPlayer> online = Optional.ofNullable(server.getPlayerList().getPlayer(player.getId()));
			send(context, AdminTexts.status(context.getSource(), player.getName(), online,
					online.map(Restrictions::of).orElseGet(() -> Restrictions.of(server).of(player.getId()))));
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		List<Restrictions.Entry> players = Restrictions.of(context.getSource().getServer()).all();
		send(context, AdminTexts.list(context.getSource(), players));
		return players.size();
	}

	private static void send(CommandContext<CommandSourceStack> context, List<Component> lines) {
		Consumer<Component> chat = line -> context.getSource().sendSuccess(() -> line, false);
		lines.forEach(chat);
	}
}
