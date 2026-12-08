package io.github.callmeiang.megaanim.client.command;

import com.mojang.brigadier.context.CommandContext;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;

/**
 * Comando de cliente {@code /megaanimacion activar|desactivar|estado}. Raíz distinta de
 * {@code /megaanim}, que es del servidor, para que no se pisen.
 */
public final class MegaAnimClientCommand {

	private MegaAnimClientCommand() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
				ClientCommandManager.literal("megaanimacion")
						.then(ClientCommandManager.literal("activar").executes(context -> set(context, true)))
						.then(ClientCommandManager.literal("desactivar").executes(context -> set(context, false)))
						.then(ClientCommandManager.literal("estado").executes(MegaAnimClientCommand::status))));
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
		return 1;
	}
}
