package io.github.callmeiang.megaanim.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Comando {@code /megaanim test [animación]}, solo para operadores. */
public final class MegaAnimCommand {

	private static final ResourceLocation DEFAULT_ANIMATION =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "test_raise");

	private static final String ANIMATION_ARGUMENT = "animacion";

	private MegaAnimCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal(MegaAnimMod.MOD_ID)
						.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.literal("test")
								.executes(context -> test(context, DEFAULT_ANIMATION))
								.then(Commands.argument(ANIMATION_ARGUMENT, ResourceLocationArgument.id())
										.executes(context -> test(context,
												ResourceLocationArgument.getId(context, ANIMATION_ARGUMENT)))))));
	}

	private static int test(CommandContext<CommandSourceStack> context, ResourceLocation animation)
			throws CommandSyntaxException {
		// Lanza el error estándar de Minecraft si no lo ejecuta un jugador (consola, bloque de comandos).
		ServerPlayer player = context.getSource().getPlayerOrException();
		MegaAnimNetworking.broadcast(player, animation);
		context.getSource().sendSuccess(() -> Component.literal("Animación enviada: " + animation), false);
		return 1;
	}
}
