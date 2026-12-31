package io.github.callmeiang.megaanim.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import io.github.callmeiang.megaanim.network.TestAnimationRequestPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Comando único {@code /megaanim}, <b>solo para operadores</b>: a los demás jugadores ni les aparece, y ajustan lo suyo
 * en la pantalla de ajustes ({@link SettingsScreenOpener}). Vive solo en el cliente:
 *
 * <ul>
 *   <li>{@code activar|desactivar|estado}: animaciones para este jugador (ajuste general).</li>
 *   <li>{@code camara activar|desactivar}: cámara cinemática para este jugador.</li>
 *   <li>{@code camara <toma>}: elige la toma de esa cámara ({@link CameraShot}) y la enciende.</li>
 *   <li>{@code info}: lista los comandos y para qué sirven.</li>
 *   <li>{@code config}: abre la pantalla de ajustes de owo-lib (la misma de Mod Menu, que es opcional).</li>
 *   <li>{@code test [animación]}: pide la animación al servidor con
 *       {@link TestAnimationRequestPayload}; el servidor comprueba el permiso ({@code TestAnimationHandler}).</li>
 * </ul>
 *
 * <p>El servidor no registra ningún {@code /megaanim}: si lo hiciera, Fabric juntaría las dos raíces al mandar el
 * árbol de comandos y los subcomandos de aquí desaparecerían del autocompletado.</p>
 *
 * <p>Todos los textos son claves de traducción ({@code assets/megaanim/lang/}): se ven en el idioma del juego.
 * Los subcomandos existen en ese idioma y en inglés ({@link CommandNames}); en esta documentación se nombran en
 * español.</p>
 */
public final class MegaAnimClientCommand {

	private static final String ANIMATION_ARGUMENT = "animacion";
	private static final String ROOT = "/" + MegaAnimMod.MOD_ID;

	/** Color de la marca del mod en el chat (morado de la Mega Evolución). */
	private static final ChatFormatting BRAND = ChatFormatting.LIGHT_PURPLE;
	private static final String RULE = "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬";

	private MegaAnimClientCommand() {
	}

	public static void register() {
		SettingsScreenOpener.register();
		ClientPlatform.get().registerCommands(new ClientPlatform.Commands() {
			@Override
			public <S extends SharedSuggestionProvider> void register(CommandDispatcher<S> dispatcher) {
				registerTree(dispatcher);
			}
		});
	}

	private static <S extends SharedSuggestionProvider> void registerTree(CommandDispatcher<S> dispatcher) {
		LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.<S>literal(MegaAnimMod.MOD_ID)
				.requires(MegaAnimClientCommand::isOperator)
				.executes(MegaAnimClientCommand::info);
		// Se registran los nombres de todos los idiomas, pero cada uno solo se ofrece (y se acepta) mientras es
		// el del idioma actual o el inglés: así el autocompletado sigue al idioma aunque se cambie sin salir.
		List<CommandNames> languages = CommandNames.loadAll(Minecraft.getInstance().getResourceManager());
		Set<String> enable = names(languages, CommandNames::enable);
		Set<String> disable = names(languages, CommandNames::disable);

		for (String name : enable) {
			root.then(MegaAnimClientCommand.<S>localized(CommandNames::enable, name).executes(context -> setAnimations(context, true)));
		}
		for (String name : disable) {
			root.then(MegaAnimClientCommand.<S>localized(CommandNames::disable, name).executes(context -> setAnimations(context, false)));
		}
		for (String name : names(languages, CommandNames::status)) {
			root.then(MegaAnimClientCommand.<S>localized(CommandNames::status, name).executes(MegaAnimClientCommand::status));
		}
		for (String name : names(languages, CommandNames::camera)) {
			LiteralArgumentBuilder<S> camera = MegaAnimClientCommand.<S>localized(CommandNames::camera, name);
			for (String on : enable) {
				camera.then(MegaAnimClientCommand.<S>localized(CommandNames::enable, on).executes(context -> setCamera(context, true)));
			}
			for (String off : disable) {
				camera.then(MegaAnimClientCommand.<S>localized(CommandNames::disable, off).executes(context -> setCamera(context, false)));
			}
			for (CameraShot shot : CameraShot.values()) {
				Function<CommandNames, String> role = names -> names.shot(shot);
				for (String shotName : names(languages, role)) {
					camera.then(MegaAnimClientCommand.<S>localized(role, shotName).executes(context -> setCameraShot(context, shot)));
				}
			}
			root.then(camera);
		}
		for (String name : names(languages, CommandNames::info)) {
			root.then(MegaAnimClientCommand.<S>localized(CommandNames::info, name).executes(MegaAnimClientCommand::info));
		}
		for (String name : names(languages, CommandNames::config)) {
			root.then(MegaAnimClientCommand.<S>localized(CommandNames::config, name).executes(MegaAnimClientCommand::openSettings));
		}
		for (String name : names(languages, CommandNames::test)) {
			// El permiso de la raíz solo oculta el comando; quien decide de verdad es el servidor.
			root.then(MegaAnimClientCommand.<S>localized(CommandNames::test, name)
					.executes(context -> requestTest(context, Optional.empty()))
					.then(RequiredArgumentBuilder.<S, ResourceLocation>argument(ANIMATION_ARGUMENT, ResourceLocationArgument.id())
							.executes(context -> requestTest(context, Optional.of(
									context.getArgument(ANIMATION_ARGUMENT, ResourceLocation.class))))));
		}
		dispatcher.register(root);
	}

	/**
	 * @return los nombres distintos de un subcomando en todos los idiomas. Brigadier fusiona los nodos que se llaman
	 *         igual, así que un nombre compartido ("info", "estado"...) se registra una sola vez.
	 */
	private static Set<String> names(List<CommandNames> languages, Function<CommandNames, String> role) {
		Set<String> names = new LinkedHashSet<>();
		for (CommandNames language : languages) {
			names.add(role.apply(language));
		}
		return names;
	}

	/** Un subcomando que solo aparece mientras {@code name} es su nombre en el idioma actual o en inglés. */
	private static <S extends SharedSuggestionProvider> LiteralArgumentBuilder<S> localized(
			Function<CommandNames, String> role, String name) {
		return LiteralArgumentBuilder.<S>literal(name).requires(source -> CommandNames.isActive(role, name));
	}

	private static boolean isOperator(SharedSuggestionProvider source) {
		return source.hasPermission(Commands.LEVEL_GAMEMASTERS);
	}

	private static int requestTest(CommandContext<?> context,
								   Optional<ResourceLocation> animation) {
		if (!ClientPlatform.get().canSend(TestAnimationRequestPayload.TYPE)) {
			// El servidor no tiene el mod.
			say(Component.translatable("megaanim.command.test.unavailable").withStyle(ChatFormatting.RED));
			return 0;
		}
		ClientPlatform.get().send(new TestAnimationRequestPayload(animation));
		return Command.SINGLE_SUCCESS;
	}

	// Al apagar algo, lo que esté en marcha lo corta el aviso de ClientSettings (ver MegaAnimClient), igual que desde
	// la pantalla de ajustes.
	private static int setAnimations(CommandContext<?> context, boolean enabled) {
		ClientSettings.setAnimationsEnabled(enabled);
		return status(context);
	}

	private static int setCamera(CommandContext<?> context, boolean enabled) {
		ClientSettings.setCameraEnabled(enabled);
		return status(context);
	}

	/** Elige la toma y, si la cámara estaba apagada, la enciende: quien elige una toma quiere verla. */
	private static int setCameraShot(CommandContext<?> context, CameraShot shot) {
		ClientSettings.setCameraShot(shot);
		ClientSettings.setCameraEnabled(true);
		return status(context);
	}

	/** Abre la pantalla de ajustes (la misma que ofrece Mod Menu) en cuanto se cierre el chat. */
	private static int openSettings(CommandContext<?> context) {
		SettingsScreenOpener.request();
		return Command.SINGLE_SUCCESS;
	}

	private static int status(CommandContext<?> context) {
		say(prefix().append(Component.translatable(ClientSettings.animationsEnabled()
				? "megaanim.command.animations.on" : "megaanim.command.animations.off")
				.withStyle(ClientSettings.animationsEnabled() ? ChatFormatting.GREEN : ChatFormatting.RED)));
		say(prefix().append(Component.translatable(ClientSettings.cameraEnabled()
				? "megaanim.command.camera.on" : "megaanim.command.camera.off")
				.withStyle(ClientSettings.cameraEnabled() ? ChatFormatting.GREEN : ChatFormatting.RED)));
		say(prefix().append(Component.translatable("megaanim.command.camera.shot",
				shotName(ClientSettings.cameraShot()).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY)));
		say(prefix().append(Component.translatable(ClientSettings.particlesEnabled()
				? "megaanim.command.particles.on" : "megaanim.command.particles.off")
				.withStyle(ClientSettings.particlesEnabled() ? ChatFormatting.GREEN : ChatFormatting.RED)));
		return Command.SINGLE_SUCCESS;
	}

	/** Ayuda con marco, estado actual y comandos en los que se puede hacer clic. */
	private static int info(CommandContext<?> context) {
		say(Component.literal(RULE).withStyle(ChatFormatting.DARK_PURPLE));
		say(Component.literal("  ✦ ").withStyle(BRAND)
				.append(Component.translatable("megaanim.info.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
				.append(Component.literal(" ✦").withStyle(BRAND)));
		say(Component.literal("  ")
				.append(badge(ClientSettings.animationsEnabled(), "megaanim.info.animations"))
				.append(Component.literal("    "))
				.append(badge(ClientSettings.cameraEnabled(), "megaanim.info.camera"))
				.append(Component.literal("    "))
				.append(badge(ClientSettings.particlesEnabled(), "megaanim.info.particles")));
		say(Component.empty());

		CommandNames names = CommandNames.current();
		say(section("megaanim.info.section.player"));
		line(names.enable(), "megaanim.info.cmd.enable");
		line(names.disable(), "megaanim.info.cmd.disable");
		line(names.camera() + " " + names.enable(), "megaanim.info.cmd.camera_enable");
		line(names.camera() + " " + names.disable(), "megaanim.info.cmd.camera_disable");
		shotsLine(names);
		line(names.status(), "megaanim.info.cmd.status");
		line(names.config(), "megaanim.info.cmd.config");
		line(names.info(), "megaanim.info.cmd.info");
		say(Component.empty());
		say(section("megaanim.info.section.operator"));
		line(names.test(), "megaanim.info.cmd.test");
		line(names.test() + " megaanim:mega_bracelet", "megaanim.info.cmd.test_animation");

		say(Component.empty());
		say(Component.literal("  ")
				.append(Component.translatable("megaanim.info.hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
		say(Component.literal(RULE).withStyle(ChatFormatting.DARK_PURPLE));
		return Command.SINGLE_SUCCESS;
	}

	/** "✔ Animaciones" en verde o "✘ Animaciones" en rojo. */
	private static MutableComponent badge(boolean enabled, String labelKey) {
		return Component.literal(enabled ? "✔ " : "✘ ")
				.append(Component.translatable(labelKey))
				.withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
	}

	private static MutableComponent section(String key) {
		return Component.literal("  ")
				.append(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.UNDERLINE));
	}

	/** Una línea de comando: al hacer clic se escribe en el chat; al pasar el ratón explica qué hace. */
	private static void line(String command, String descriptionKey) {
		String full = ROOT + " " + command;
		Component hover = Component.literal(full).withStyle(ChatFormatting.AQUA)
				.append(Component.literal("\n"))
				.append(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY))
				.append(Component.literal("\n\n"))
				.append(Component.translatable("megaanim.info.hover").withStyle(ChatFormatting.YELLOW));
		MutableComponent commandText = Component.literal(full).withStyle(style -> style
				.withColor(ChatFormatting.AQUA)
				.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, full))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)));
		say(Component.literal("   » ").withStyle(BRAND)
				.append(commandText)
				.append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
				.append(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY)));
	}

	/**
	 * "/megaanim camara &lt;toma&gt; - explicación", y debajo cada toma con su nombre visible; al hacer clic en una, se
	 * escribe su comando en el chat.
	 */
	private static void shotsLine(CommandNames names) {
		String base = ROOT + " " + names.camera() + " ";
		say(Component.literal("   » ").withStyle(BRAND)
				.append(Component.literal(base + "<…>").withStyle(ChatFormatting.AQUA))
				.append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
				.append(Component.translatable("megaanim.info.cmd.camera_shot").withStyle(ChatFormatting.GRAY)));
		MutableComponent options = Component.literal("      ");
		CameraShot current = ClientSettings.cameraShot();
		for (CameraShot shot : CameraShot.values()) {
			String full = base + names.shot(shot);
			options.append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
					.append(shotName(shot).withStyle(style -> style
							.withColor(shot == current ? ChatFormatting.GOLD : ChatFormatting.AQUA)
							.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, full))
							.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
									Component.literal(full).withStyle(ChatFormatting.AQUA)))))
					.append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
		}
		say(options);
	}

	/** El nombre visible de una toma; es el mismo que muestra la pantalla de ajustes. */
	private static MutableComponent shotName(CameraShot shot) {
		return Component.translatable("text.config.megaanim-client.option.cameraShot.value." + shot.id());
	}

	/** Un mensaje en el chat, solo para este jugador. */
	private static void say(Component message) {
		Minecraft client = Minecraft.getInstance();
		client.gui.getChat().addMessage(message);
		client.getNarrator().sayNow(message);
	}

	private static MutableComponent prefix() {
		return Component.literal("✦ ").withStyle(BRAND)
				.append(Component.literal("MegaAnim ").withStyle(ChatFormatting.GOLD))
				.append(Component.literal("» ").withStyle(ChatFormatting.DARK_GRAY));
	}
}
