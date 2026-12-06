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

	/** Registra los paquetes. Debe llamarse en el init común: lo necesitan servidor y cliente. */
	public static void registerPayloads() {
		PayloadTypeRegistry.playS2C().register(PlayAnimationPayload.TYPE, PlayAnimationPayload.STREAM_CODEC);
	}

	/**
	 * Pide al propio jugador, y a todos los que lo tienen cargado, que reproduzcan una animación sobre él.
	 * A los clientes sin el mod no se les envía nada.
	 */
	public static void broadcast(ServerPlayer player, ResourceLocation animation) {
		PlayAnimationPayload payload = new PlayAnimationPayload(player.getUUID(), animation);

		// PlayerLookup.tracking no garantiza incluir al propio jugador: se añade aparte,
		// y al usar un conjunto nadie recibe el paquete dos veces.
		Set<ServerPlayer> recipients = new HashSet<>(PlayerLookup.tracking(player));
		recipients.add(player);

		for (ServerPlayer recipient : recipients) {
			if (ServerPlayNetworking.canSend(recipient, PlayAnimationPayload.TYPE)) {
				ServerPlayNetworking.send(recipient, payload);
			}
		}
	}
}
