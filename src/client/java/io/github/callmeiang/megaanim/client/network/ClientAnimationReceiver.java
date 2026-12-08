package io.github.callmeiang.megaanim.client.network;

import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.OptionalInt;

/** Recibe los paquetes de animación del servidor. */
public final class ClientAnimationReceiver {

	private ClientAnimationReceiver() {
	}

	public static void register() {
		// Fabric ejecuta este receptor en el hilo del cliente.
		ClientPlayNetworking.registerGlobalReceiver(PlayAnimationPayload.TYPE, (payload, context) -> {
			if (!ClientSettings.animationsEnabled()) {
				return;
			}
			ClientLevel level = context.client().level;
			// Si el jugador no está cargado en este cliente, no hay nada que animar.
			if (level != null && level.getPlayerByUUID(payload.playerId()) instanceof AbstractClientPlayer player) {
				OptionalInt duration = AnimationPlayer.play(player, payload.animation(), payload.startTick());
				// La cámara solo gira para quien se anima, y solo si la ve desde el principio.
				if (duration.isPresent() && payload.startTick() == 0 && player == context.client().player) {
					CinematicCamera.start(duration.getAsInt());
				}
			}
		});
	}
}
