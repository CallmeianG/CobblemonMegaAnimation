package io.github.callmeiang.megaanim.network;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Recuerda qué jugadores se están animando, para que quien entre en su alcance a mitad de la
 * animación la vea desde el punto en que va. Cada animación se recuerda durante su propia duración
 * (la que declara su archivo de datos, o la de respaldo si no se conoce).
 *
 * <p>Todo se usa desde el hilo del servidor.</p>
 */
final class ActiveAnimations {

	private record Entry(ResourceLocation animation, int durationTicks, long startGameTime) {
	}

	private record PendingJoin(ServerPlayer viewer, UUID animatedPlayerId) {
	}

	private static final Map<UUID, Entry> ACTIVE = new HashMap<>();
	private static final List<PendingJoin> PENDING = new ArrayList<>();

	private ActiveAnimations() {
	}

	static void register() {
		EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
			if (tracked instanceof ServerPlayer && ACTIVE.containsKey(tracked.getUUID())) {
				// Fabric avisa ANTES de que se envíe al cliente el jugador que empieza a ver. Si se
				// mandara ahora, el cliente no lo encontraría: se envía al final del tick.
				PENDING.add(new PendingJoin(viewer, tracked.getUUID()));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(ActiveAnimations::sendPending);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUUID()));
		// En un solo jugador el proceso sigue vivo al cambiar de mundo: no arrastrar datos.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ACTIVE.clear();
			PENDING.clear();
		});
	}

	/** Anota que este jugador acaba de empezar una animación. */
	static void started(ServerPlayer player, ResourceLocation animation, int durationTicks) {
		ACTIVE.put(player.getUUID(), new Entry(animation, durationTicks, gameTime(player.server)));
	}

	private static void sendPending(MinecraftServer server) {
		for (PendingJoin join : PENDING) {
			Entry entry = ACTIVE.get(join.animatedPlayerId());
			if (entry == null) {
				continue;
			}
			long elapsed = gameTime(server) - entry.startGameTime();
			if (elapsed >= entry.durationTicks()) {
				ACTIVE.remove(join.animatedPlayerId()); // caducada
				continue;
			}
			MegaAnimNetworking.send(join.viewer(),
					new PlayAnimationPayload(join.animatedPlayerId(), entry.animation(), (int) elapsed));
		}
		PENDING.clear();
	}

	private static long gameTime(MinecraftServer server) {
		return server.overworld().getGameTime();
	}
}
