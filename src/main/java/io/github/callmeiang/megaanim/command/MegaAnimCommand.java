package io.github.callmeiang.megaanim.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.detect.ActivatorLookup;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.ActivatorAnimations;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando {@code /megaanim test [animación]}, solo para operadores.
 *
 * <ul>
 *   <li>Sin argumento: lanza la animación que el selector elige para el activador equipado.</li>
 *   <li>Con argumento: lanza esa animación; usa la duración de la entrada que la declara, si hay alguna.</li>
 * </ul>
 *
 * <p>El resto de {@code /megaanim} ({@code activar|desactivar|estado}) es del cliente: lo registra
 * {@code MegaAnimClientCommand}, que también reenvía aquí {@code test}. Si cambia la raíz o los
 * argumentos de este comando, hay que cambiarlos allí también.</p>
 */
public final class MegaAnimCommand {

	private static final String ANIMATION_ARGUMENT = "animacion";

	private MegaAnimCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal(MegaAnimMod.MOD_ID)
						.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.literal("test")
								.executes(MegaAnimCommand::testSelected)
								.then(Commands.argument(ANIMATION_ARGUMENT, ResourceLocationArgument.id())
										.executes(context -> testAnimation(context,
												ResourceLocationArgument.getId(context, ANIMATION_ARGUMENT)))))));
	}

	/** Lanza la animación que el selector elige para el activador que lleva el jugador. */
	private static int testSelected(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		// Lanza el error estándar de Minecraft si no lo ejecuta un jugador (consola, bloque de comandos).
		ServerPlayer player = context.getSource().getPlayerOrException();
		ActivatorAnimation chosen = AnimationSelector.select(ActivatorLookup.findMegaActivator(player));
		MegaAnimNetworking.broadcast(player, chosen.animation(), chosen.durationTicks());
		context.getSource().sendSuccess(() -> Component.literal(
				"Animación enviada: " + chosen.animation() + " (" + chosen.id() + ")"), false);
		return 1;
	}

	private static int testAnimation(CommandContext<CommandSourceStack> context, ResourceLocation animation)
			throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		int duration = ActivatorAnimations.findByAnimation(animation)
				.map(ActivatorAnimation::durationTicks)
				.orElse(MegaAnimNetworking.FALLBACK_DURATION_TICKS);
		MegaAnimNetworking.broadcast(player, animation, duration);
		context.getSource().sendSuccess(() -> Component.literal("Animación enviada: " + animation), false);
		return 1;
	}
}
