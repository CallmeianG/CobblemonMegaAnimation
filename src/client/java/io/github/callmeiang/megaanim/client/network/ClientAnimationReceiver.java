package io.github.callmeiang.megaanim.client.network;

import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

/** Recibe los paquetes de animación del servidor. */
public final class ClientAnimationReceiver {

	private ClientAnimationReceiver() {
	}

	public static void register() {
		// Fabric ejecuta este receptor en el hilo del cliente.
		ClientPlayNetworking.registerGlobalReceiver(PlayAnimationPayload.TYPE, (payload, context) -> {
			ClientLevel level = context.client().level;
			// Si el jugador no está cargado en este cliente, no hay nada que animar.
			if (level != null && level.getPlayerByUUID(payload.playerId()) instanceof AbstractClientPlayer player) {
				AnimationPlayer.play(player, payload.animation());
			}
		});
	}
}
