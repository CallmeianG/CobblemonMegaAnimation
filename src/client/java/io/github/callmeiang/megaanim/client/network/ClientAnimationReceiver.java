package io.github.callmeiang.megaanim.client.network;

import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.client.effects.MegaKeyMomentEffects;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.network.ReleaseHoldPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.OptionalInt;
import java.util.UUID;

/** Recibe los paquetes de animación del servidor. */
public final class ClientAnimationReceiver {

	private ClientAnimationReceiver() {
	}

	public static void register() {
		// Fabric ejecuta estos receptores en el hilo del cliente.
		ClientPlayNetworking.registerGlobalReceiver(PlayAnimationPayload.TYPE, (payload, context) -> {
			if (!ClientSettings.animationsEnabled()) {
				return;
			}
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player == null) {
				return;
			}
			int holdTick = payload.holdAtKey() ? payload.keyTick() : -1;
			OptionalInt duration = AnimationPlayer.play(player, payload.animation(), payload.startTick(), holdTick,
					payload.loopFromTick());
			if (duration.isPresent()) {
				MegaKeyMomentEffects.started(player, payload.startTick(), payload.keyTick(), payload.holdAtKey(),
						payload.activatorPosition());
			}
			// La cámara solo gira para quien se anima, y solo si la ve desde el principio. Su recorrido cuenta
			// con la pausa prevista; si la pausa dura más, espera al final del giro hasta que acabe la animación.
			if (duration.isPresent() && payload.startTick() == 0 && player == context.client().player
					&& ClientSettings.cameraEnabled()) {
				int expectedHold = payload.holdAtKey() ? payload.expectedHoldTicks() : 0;
				CinematicCamera.start(duration.getAsInt() + expectedHold);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ReleaseHoldPayload.TYPE, (payload, context) -> {
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player != null) {
				AnimationPlayer.release(player);
				MegaKeyMomentEffects.released(player);
			}
		});
	}

	/** @return el jugador si está cargado en este cliente; si no, no hay nada que animar */
	private static AbstractClientPlayer findPlayer(Minecraft client, UUID playerId) {
		ClientLevel level = client.level;
		return level != null && level.getPlayerByUUID(playerId) instanceof AbstractClientPlayer player ? player : null;
	}
}
