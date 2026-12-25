package io.github.callmeiang.megaanim.client.network;

import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.client.effects.MegaKeyMomentEffects;
import io.github.callmeiang.megaanim.client.effects.TeraEffects;
import io.github.callmeiang.megaanim.network.AnimationGroupPayload;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.network.ReleaseHoldPayload;
import io.github.callmeiang.megaanim.network.TeraEffectsPayload;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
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
		ClientPlayNetworking.registerGlobalReceiver(AnimationGroupPayload.TYPE,
				(payload, context) -> AnimationGroups.announced(payload.playerId(), payload.group()));
		ClientPlayNetworking.registerGlobalReceiver(PlayAnimationPayload.TYPE, (payload, context) -> {
			AnimationGroup group = AnimationGroups.arrived(payload.playerId(), payload.animation());
			if (!ClientSettings.animationsEnabled(group)) {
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
				MegaKeyMomentEffects.started(player, payload.animation(), payload.startTick(), payload.keyTick(),
						payload.holdAtKey(), payload.activatorPosition());
			}
			// La cámara solo se mueve para quien se anima, y solo si la ve desde el principio.
			if (duration.isPresent() && payload.startTick() == 0 && player == context.client().player
					&& ClientSettings.cameraEnabled(group)) {
				CinematicCamera.start(duration.getAsInt(), payload.keyTick(), payload.holdAtKey(), group);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(TeraEffectsPayload.TYPE, (payload, context) -> {
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player != null && ClientSettings.animationsEnabled(AnimationGroups.of(payload.playerId()))) {
				TeraEffects.started(player, payload.teraType(), payload.pokemonEntityId());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ReleaseHoldPayload.TYPE, (payload, context) -> {
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player != null) {
				AnimationPlayer.release(player);
				MegaKeyMomentEffects.released(player);
				if (player == context.client().player) {
					CinematicCamera.released();
				}
			}
		});
	}

	/** @return el jugador si está cargado en este cliente; si no, no hay nada que animar */
	private static AbstractClientPlayer findPlayer(Minecraft client, UUID playerId) {
		ClientLevel level = client.level;
		return level != null && level.getPlayerByUUID(playerId) instanceof AbstractClientPlayer player ? player : null;
	}
}
