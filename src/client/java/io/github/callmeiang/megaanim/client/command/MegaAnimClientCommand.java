package io.github.callmeiang.megaanim.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;

/**
 * Comando único {@code /megaanim}, registrado en el cliente:
 *
 * <ul>
 *   <li>{@code activar|desactivar|estado}: preferencia de este jugador; se resuelve aquí.</li>
 *   <li>{@code test [animación]} (operadores): se reenvía tal cual al servidor, que lo ejecuta
 *       ({@code MegaAnimCommand}).</li>
 * </ul>
 *
 * <p><b>Frágil:</b> la raíz se llama igual que la del servidor. Fabric solo deja pasar al servidor un comando
 * cuya raíz el cliente no conoce ({@code ClientCommandInternals.isIgnoredException}); con
 * {@code /megaanim test} el cliente fallaría con "argumento desconocido" y no lo enviaría. Por eso
 * {@code test} existe también aquí y manda el paquete {@link ServerboundChatCommandPacket} directamente:
 * {@code ClientPacketListener.sendCommand} volvería a pasar por este mismo comando.</p>
 */
public final class MegaAnimClientCommand {

	private static final String ANIMATION_ARGUMENT = "animacion";

	private MegaAnimClientCommand() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
				ClientCommandManager.literal(MegaAnimMod.MOD_ID)
						.then(ClientCommandManager.literal("activar").executes(context -> set(context, true)))
						.then(ClientCommandManager.literal("desactivar").executes(context -> set(context, false)))
						.then(ClientCommandManager.literal("estado").executes(MegaAnimClientCommand::status))
						// El permiso aquí solo oculta la opción; quien decide de verdad es el servidor.
						.then(ClientCommandManager.literal("test")
								.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
								.executes(MegaAnimClientCommand::forwardToServer)
								.then(ClientCommandManager.argument(ANIMATION_ARGUMENT, ResourceLocationArgument.id())
										.executes(MegaAnimClientCommand::forwardToServer)))));
	}

	/** Manda al servidor el comando tal como se escribió (sin la barra). */
	private static int forwardToServer(CommandContext<FabricClientCommandSource> context) {
		context.getSource().getPlayer().connection.send(new ServerboundChatCommandPacket(context.getInput()));
		return Command.SINGLE_SUCCESS;
	}

	private static int set(CommandContext<FabricClientCommandSource> context, boolean enabled) {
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

	private static int status(CommandContext<FabricClientCommandSource> context) {
		context.getSource().sendFeedback(Component.literal(ClientSettings.animationsEnabled()
				? "Animaciones de mega activadas."
				: "Animaciones de mega desactivadas (solo para ti)."));
		return Command.SINGLE_SUCCESS;
	}
}
