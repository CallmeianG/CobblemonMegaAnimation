package io.github.callmeiang.megaanim.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;

/** Lado servidor de la red del mod: registro de paquetes y envío. */
public final class MegaAnimNetworking {

	private MegaAnimNetworking() {
	}

	/**
	 * Registra los paquetes y el seguimiento de animaciones en curso. Debe llamarse en el init común:
	 * los paquetes los necesitan servidor y cliente.
	 */
	public static void register() {
		PayloadTypeRegistry.playS2C().register(PlayAnimationPayload.TYPE, PlayAnimationPayload.STREAM_CODEC);
		ActiveAnimations.register();
	}

	/**
	 * Pide al propio jugador, y a todos los que lo tienen cargado, que reproduzcan una animación sobre él.
	 * Quien empiece a verlo mientras dura la recibirá desde el punto en que vaya.
	 */
	public static void broadcast(ServerPlayer player, ResourceLocation animation) {
		ActiveAnimations.started(player, animation);
		PlayAnimationPayload payload = new PlayAnimationPayload(player.getUUID(), animation, 0);

		// PlayerLookup.tracking no garantiza incluir al propio jugador: se añade aparte,
		// y al usar un conjunto nadie recibe el paquete dos veces.
		Set<ServerPlayer> recipients = new HashSet<>(PlayerLookup.tracking(player));
		recipients.add(player);

		for (ServerPlayer recipient : recipients) {
			send(recipient, payload);
		}
	}

	/** Envía el paquete. A los clientes sin el mod no se les envía nada. */
	static void send(ServerPlayer recipient, PlayAnimationPayload payload) {
		if (ServerPlayNetworking.canSend(recipient, PlayAnimationPayload.TYPE)) {
			ServerPlayNetworking.send(recipient, payload);
		}
	}
}
