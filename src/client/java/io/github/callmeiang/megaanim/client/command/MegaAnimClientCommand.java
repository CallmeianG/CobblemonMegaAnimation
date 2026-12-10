package io.github.callmeiang.megaanim.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.network.TestAnimationRequestPayload;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.commands.Commands;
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
 * Comando único {@code /megaanim}. Vive solo en el cliente:
 *
 * <ul>
 *   <li>{@code activar|desactivar|estado}: animaciones de mega para este jugador.</li>
 *   <li>{@code camara activar|desactivar}: cámara cinemática para este jugador.</li>
 *   <li>{@code info}: lista los comandos y para qué sirven.</li>
 *   <li>{@code test [animación]} (operadores): pide la animación al servidor con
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
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal(MegaAnimMod.MOD_ID)
					.executes(MegaAnimClientCommand::info);
			// Se registran los nombres de todos los idiomas, pero cada uno solo se ofrece (y se acepta) mientras es
			// el del idioma actual o el inglés: así el autocompletado sigue al idioma aunque se cambie sin salir.
			List<CommandNames> languages = CommandNames.loadAll(Minecraft.getInstance().getResourceManager());
			Set<String> enable = names(languages, CommandNames::enable);
			Set<String> disable = names(languages, CommandNames::disable);

			for (String name : enable) {
				root.then(localized(CommandNames::enable, name).executes(context -> setAnimations(context, true)));
			}
			for (String name : disable) {
				root.then(localized(CommandNames::disable, name).executes(context -> setAnimations(context, false)));
			}
			for (String name : names(languages, CommandNames::status)) {
				root.then(localized(CommandNames::status, name).executes(MegaAnimClientCommand::status));
			}
			for (String name : names(languages, CommandNames::camera)) {
				LiteralArgumentBuilder<FabricClientCommandSource> camera = localized(CommandNames::camera, name);
				for (String on : enable) {
					camera.then(localized(CommandNames::enable, on).executes(context -> setCamera(context, true)));
				}
				for (String off : disable) {
					camera.then(localized(CommandNames::disable, off).executes(context -> setCamera(context, false)));
				}
				root.then(camera);
			}
			for (String name : names(languages, CommandNames::info)) {
				root.then(localized(CommandNames::info, name).executes(MegaAnimClientCommand::info));
			}
			for (String name : names(languages, CommandNames::test)) {
				// El permiso aquí solo oculta la opción; quien decide de verdad es el servidor.
				root.then(ClientCommandManager.literal(name)
						.requires(source -> CommandNames.isActive(CommandNames::test, name) && isOperator(source))
						.executes(context -> requestTest(context, Optional.empty()))
						.then(ClientCommandManager.argument(ANIMATION_ARGUMENT, ResourceLocationArgument.id())
								.executes(context -> requestTest(context, Optional.of(
										context.getArgument(ANIMATION_ARGUMENT, ResourceLocation.class))))));
			}
			dispatcher.register(root);
		});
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
	private static LiteralArgumentBuilder<FabricClientCommandSource> localized(Function<CommandNames, String> role,
																			   String name) {
		return ClientCommandManager.literal(name).requires(source -> CommandNames.isActive(role, name));
	}
	private static boolean isOperator(FabricClientCommandSource source) {
		return source.hasPermission(Commands.LEVEL_GAMEMASTERS);
	}

	private static int requestTest(CommandContext<FabricClientCommandSource> context,
								   Optional<ResourceLocation> animation) {
		if (!ClientPlayNetworking.canSend(TestAnimationRequestPayload.TYPE)) {
			// El servidor no tiene el mod.
			context.getSource().sendError(Component.translatable("megaanim.command.test.unavailable"));
			return 0;
		}
		ClientPlayNetworking.send(new TestAnimationRequestPayload(animation));
		return Command.SINGLE_SUCCESS;
	}

	private static int setAnimations(CommandContext<FabricClientCommandSource> context, boolean enabled) {
		ClientSettings.setAnimationsEnabled(enabled);
		if (!enabled) {
			// Cortar lo que esté en marcha.
			for (AbstractClientPlayer player : context.getSource().getWorld().players()) {
				AnimationPlayer.stop(player);
			}
			CinematicCamera.stop();
		}
		return status(context);
	}

	private static int setCamera(CommandContext<FabricClientCommandSource> context, boolean enabled) {
		ClientSettings.setCameraEnabled(enabled);
		if (!enabled) {
			CinematicCamera.stop(); // si estaba girando, se devuelve la vista ya
		}
		return status(context);
	}

	private static int status(CommandContext<FabricClientCommandSource> context) {
		FabricClientCommandSource source = context.getSource();
		source.sendFeedback(prefix().append(Component.translatable(ClientSettings.animationsEnabled()
				? "megaanim.command.animations.on" : "megaanim.command.animations.off")
				.withStyle(ClientSettings.animationsEnabled() ? ChatFormatting.GREEN : ChatFormatting.RED)));
		source.sendFeedback(prefix().append(Component.translatable(ClientSettings.cameraEnabled()
				? "megaanim.command.camera.on" : "megaanim.command.camera.off")
				.withStyle(ClientSettings.cameraEnabled() ? ChatFormatting.GREEN : ChatFormatting.RED)));
		return Command.SINGLE_SUCCESS;
	}

	/** Ayuda con marco, estado actual y comandos en los que se puede hacer clic. */
	private static int info(CommandContext<FabricClientCommandSource> context) {
		FabricClientCommandSource source = context.getSource();
		source.sendFeedback(Component.literal(RULE).withStyle(ChatFormatting.DARK_PURPLE));
		source.sendFeedback(Component.literal("  ✦ ").withStyle(BRAND)
				.append(Component.translatable("megaanim.info.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
				.append(Component.literal(" ✦").withStyle(BRAND)));
		source.sendFeedback(Component.literal("  ")
				.append(badge(ClientSettings.animationsEnabled(), "megaanim.info.animations"))
				.append(Component.literal("    "))
				.append(badge(ClientSettings.cameraEnabled(), "megaanim.info.camera")));
		source.sendFeedback(Component.empty());

		CommandNames names = CommandNames.current();
		source.sendFeedback(section("megaanim.info.section.player"));
		line(source, names.enable(), "megaanim.info.cmd.enable");
		line(source, names.disable(), "megaanim.info.cmd.disable");
		line(source, names.camera() + " " + names.enable(), "megaanim.info.cmd.camera_enable");
		line(source, names.camera() + " " + names.disable(), "megaanim.info.cmd.camera_disable");
		line(source, names.status(), "megaanim.info.cmd.status");
		line(source, names.info(), "megaanim.info.cmd.info");
		if (isOperator(source)) {
			source.sendFeedback(Component.empty());
			source.sendFeedback(section("megaanim.info.section.operator"));
			line(source, names.test(), "megaanim.info.cmd.test");
			line(source, names.test() + " megaanim:mega_bracelet", "megaanim.info.cmd.test_animation");
		}

		source.sendFeedback(Component.empty());
		source.sendFeedback(Component.literal("  ")
				.append(Component.translatable("megaanim.info.hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
		source.sendFeedback(Component.literal(RULE).withStyle(ChatFormatting.DARK_PURPLE));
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
	private static void line(FabricClientCommandSource source, String command, String descriptionKey) {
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
		source.sendFeedback(Component.literal("   » ").withStyle(BRAND)
				.append(commandText)
				.append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
				.append(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY)));
	}

	private static MutableComponent prefix() {
		return Component.literal("✦ ").withStyle(BRAND)
				.append(Component.literal("MegaAnim ").withStyle(ChatFormatting.GOLD))
				.append(Component.literal("» ").withStyle(ChatFormatting.DARK_GRAY));
	}
}
