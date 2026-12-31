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
import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import io.github.callmeiang.megaanim.network.AnimationGroupPayload;
import io.github.callmeiang.megaanim.network.CustomAnimationPayload;
import io.github.callmeiang.megaanim.network.DynamaxEffectsPayload;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.network.ReleaseHoldPayload;
import io.github.callmeiang.megaanim.network.StopAnimationPayload;
import io.github.callmeiang.megaanim.network.TeraEffectsPayload;
import io.github.callmeiang.megaanim.network.ZMoveEffectsPayload;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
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
		ClientPlatform.get().receive(AnimationGroupPayload.TYPE,
				payload -> AnimationGroups.announced(payload.playerId(), payload.group()));
		ClientPlatform.get().receive(PlayAnimationPayload.TYPE, payload -> {
			AnimationGroup group = AnimationGroups.arrived(payload.playerId(), payload.animation());
			if (!ClientSettings.animationsEnabled(group)) {
				return;
			}
			Optional<Outcome> outcome = CustomAnimationFile.outcomeOf(payload.animation());
			if (CustomAnimationFile.isCustom(payload.animation()) && !CustomAnimations.shown(Minecraft.getInstance(), payload.playerId())) {
				return;
			}
			AbstractClientPlayer player = findPlayer(Minecraft.getInstance(), payload.playerId());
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
				if (payload.startTick() == 0 && player == Minecraft.getInstance().player && ClientSettings.cameraEnabled(group)) {
					CinematicCamera.startPath(Math.min(duration.getAsInt(), CustomAnimationFile.MAX_TICKS), payload.animation(), victory);
				}
				return;
			}
			// La cámara solo se mueve para quien se anima, y solo si la ve desde el principio.
			if (duration.isPresent() && payload.startTick() == 0 && player == Minecraft.getInstance().player
					&& ClientSettings.cameraEnabled(group)) {
				CinematicCamera.start(duration.getAsInt(), payload.keyTick(), payload.holdAtKey(), group);
			}
		});
		ClientPlatform.get().receive(TeraEffectsPayload.TYPE, payload -> {
			AbstractClientPlayer player = findPlayer(Minecraft.getInstance(), payload.playerId());
			if (player != null && ClientSettings.animationsEnabled(AnimationGroups.of(payload.playerId()))) {
				TeraEffects.started(player, payload.teraType(), payload.pokemonEntityId());
			}
		});
		ClientPlatform.get().receive(DynamaxEffectsPayload.TYPE, payload -> {
			AbstractClientPlayer player = findPlayer(Minecraft.getInstance(), payload.playerId());
			if (player != null && ClientSettings.animationsEnabled(AnimationGroups.of(payload.playerId()))) {
				DynamaxEffects.started(player, payload.ball(), payload.pokemonEntityId());
			}
		});
		ClientPlatform.get().receive(ZMoveEffectsPayload.TYPE, payload -> {
			AbstractClientPlayer player = findPlayer(Minecraft.getInstance(), payload.playerId());
			if (player != null && ClientSettings.animationsEnabled(AnimationGroups.of(payload.playerId()))) {
				ZMoveEffects.started(player, payload.crystalType(), payload.pokemonEntityId());
			}
		});
		ClientPlatform.get().receive(CustomAnimationPayload.TYPE,
				payload -> CustomAnimations.received(payload.animation(), payload.file()));
		ClientPlatform.get().receive(StopAnimationPayload.TYPE, payload -> {
			AbstractClientPlayer player = findPlayer(Minecraft.getInstance(), payload.playerId());
			if (player != null) {
				AnimationPlayer.stopSmoothly(player);
				if (player == Minecraft.getInstance().player) {
					CinematicCamera.stop();
				}
			}
		});
		ClientPlatform.get().receive(ReleaseHoldPayload.TYPE, payload -> {
			AbstractClientPlayer player = findPlayer(Minecraft.getInstance(), payload.playerId());
			if (player != null) {
				AnimationPlayer.release(player);
				MegaKeyMomentEffects.released(player);
				if (player == Minecraft.getInstance().player) {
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
