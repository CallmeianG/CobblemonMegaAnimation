package io.github.callmeiang.megaanim.client.network;

import io.github.callmeiang.megaanim.battleend.CustomAnimationFile;
import io.github.callmeiang.megaanim.battleend.Outcome;
import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.CustomAnimations;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.client.effects.BattleEndEffects;
import io.github.callmeiang.megaanim.client.effects.DynamaxEffects;
import io.github.callmeiang.megaanim.client.effects.MegaKeyMomentEffects;
import io.github.callmeiang.megaanim.client.effects.TeraEffects;
import io.github.callmeiang.megaanim.client.effects.ZMoveEffects;
import io.github.callmeiang.megaanim.network.AnimationGroupPayload;
import io.github.callmeiang.megaanim.network.CustomAnimationPayload;
import io.github.callmeiang.megaanim.network.DynamaxEffectsPayload;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.network.ReleaseHoldPayload;
import io.github.callmeiang.megaanim.network.StopAnimationPayload;
import io.github.callmeiang.megaanim.network.TeraEffectsPayload;
import io.github.callmeiang.megaanim.network.ZMoveEffectsPayload;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.Optional;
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
			Optional<Outcome> outcome = CustomAnimationFile.outcomeOf(payload.animation());
			if (CustomAnimationFile.isCustom(payload.animation()) && !CustomAnimations.shown(context.client(), payload.playerId())) {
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
			if (duration.isPresent() && outcome.isPresent()) {
				boolean victory = outcome.get() == Outcome.VICTORY;
				BattleEndEffects.started(player, payload.animation(), victory, payload.startTick());
				if (payload.startTick() == 0 && player == context.client().player && ClientSettings.cameraEnabled(group)) {
					CinematicCamera.startPath(Math.min(duration.getAsInt(), CustomAnimationFile.MAX_TICKS), payload.animation(), victory);
				}
				return;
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
		ClientPlayNetworking.registerGlobalReceiver(DynamaxEffectsPayload.TYPE, (payload, context) -> {
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player != null && ClientSettings.animationsEnabled(AnimationGroups.of(payload.playerId()))) {
				DynamaxEffects.started(player, payload.ball(), payload.pokemonEntityId());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ZMoveEffectsPayload.TYPE, (payload, context) -> {
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player != null && ClientSettings.animationsEnabled(AnimationGroups.of(payload.playerId()))) {
				ZMoveEffects.started(player, payload.crystalType(), payload.pokemonEntityId());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(CustomAnimationPayload.TYPE,
				(payload, context) -> CustomAnimations.received(payload.animation(), payload.file()));
		ClientPlayNetworking.registerGlobalReceiver(StopAnimationPayload.TYPE, (payload, context) -> {
			AbstractClientPlayer player = findPlayer(context.client(), payload.playerId());
			if (player != null) {
				AnimationPlayer.stopSmoothly(player);
				if (player == context.client().player) {
					CinematicCamera.stop();
				}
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
