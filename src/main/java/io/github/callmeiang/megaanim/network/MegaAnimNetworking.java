package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Lado servidor de la red del mod: registro de paquetes y envío. */
public final class MegaAnimNetworking {

	/** Duración que se asume cuando no se conoce la de la animación (10 s). */
	public static final int FALLBACK_DURATION_TICKS = 200;

	private MegaAnimNetworking() {
	}

	/**
	 * Registra los paquetes y el seguimiento de animaciones en curso. Debe llamarse en el init común:
	 * los paquetes los necesitan servidor y cliente.
	 */
	public static void register() {
		PayloadTypeRegistry.playS2C().register(PlayAnimationPayload.TYPE, PlayAnimationPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ReleaseHoldPayload.TYPE, ReleaseHoldPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(TeraEffectsPayload.TYPE, TeraEffectsPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(AnimationGroupPayload.TYPE, AnimationGroupPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(TestAnimationRequestPayload.TYPE, TestAnimationRequestPayload.STREAM_CODEC);
		ActiveAnimations.register();
	}

	/**
	 * Pide al propio jugador, y a todos los que lo tienen cargado, que reproduzcan una animación sobre él.
	 * Quien empiece a verlo mientras dura la recibirá desde el punto en que vaya.
	 *
	 * @param group             apartado del menú: el del activador, aunque la animación sea la de broma
	 * @param keyTick           tick del momento clave, o {@link PlayAnimationPayload#NO_TICK}
	 * @param loopFromTick      durante la pausa, repetir desde este tick hasta {@code keyTick}, o
	 *                          {@link PlayAnimationPayload#NO_TICK} para quedarse en la pose
	 * @param holdAtKey         quedarse en la pose de {@code keyTick} hasta {@link #releaseHold}
	 * @param expectedHoldTicks cuánto se espera que dure esa pausa (informativo)
	 * @param activatorPosition dónde está el activador en la pose clave (para la esfera de luz), o vacío
	 */
	public static void broadcast(ServerPlayer player, AnimationGroup group, ResourceLocation animation, int durationTicks, int keyTick,
								 int loopFromTick, boolean holdAtKey, int expectedHoldTicks,
								 Optional<Vec3> activatorPosition) {
		boolean hold = holdAtKey && keyTick >= 0;
		ActiveAnimations.started(player, group, animation, durationTicks, keyTick, loopFromTick, hold, expectedHoldTicks,
				activatorPosition);
		// Delante de cada animación, su apartado del menú: el cliente decide con él qué enseña.
		sendToViewers(player, new AnimationGroupPayload(player.getUUID(), group.id()));
		sendToViewers(player, new PlayAnimationPayload(player.getUUID(), animation, 0, keyTick, loopFromTick, hold,
				expectedHoldTicks, activatorPosition));
	}

	/** Suelta la pausa de la animación de este jugador, para que termine. Sin pausa en curso, no hace nada. */
	public static void releaseHold(ServerPlayer player) {
		if (ActiveAnimations.released(player)) {
			sendToViewers(player, new ReleaseHoldPayload(player.getUUID()));
		}
	}

	/** Datos de la tera para los efectos; se envía justo después de {@link #broadcast} de su animación. */
	public static void broadcastTeraEffects(ServerPlayer player, String teraType, int pokemonEntityId) {
		sendToViewers(player, new TeraEffectsPayload(player.getUUID(), teraType, pokemonEntityId));
	}

	private static void sendToViewers(ServerPlayer player, CustomPacketPayload payload) {
		// PlayerLookup.tracking no garantiza incluir al propio jugador: se añade aparte,
		// y al usar un conjunto nadie recibe el paquete dos veces.
		Set<ServerPlayer> recipients = new HashSet<>(PlayerLookup.tracking(player));
		recipients.add(player);

		for (ServerPlayer recipient : recipients) {
			send(recipient, payload);
		}
	}

	/** Envía el paquete. A los clientes sin el mod no se les envía nada. */
	static void send(ServerPlayer recipient, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(recipient, payload.type())) {
			ServerPlayNetworking.send(recipient, payload);
		}
	}
}
