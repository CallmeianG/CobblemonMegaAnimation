package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.admin.Restrictions;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Recuerda qué jugadores se están animando, para que quien entre en su alcance a mitad de la
 * animación la vea desde el punto en que va. Cada animación se recuerda durante su propia duración
 * (la que declara su archivo de datos, o la de respaldo si no se conoce) más lo que haya durado su pausa.
 *
 * <p>Todo se usa desde el hilo del servidor.</p>
 */
final class ActiveAnimations {

	private static final long NOT_RELEASED = -1;

	/** Estado de una animación en curso. {@code releaseGameTime} solo cambia al soltar la pausa. */
	private static final class Entry {
		private final AnimationGroup group;
		private final ResourceLocation animation;
		private final int durationTicks;
		private final int keyTick;
		private final int loopFromTick;
		private final boolean holdAtKey;
		private final int expectedHoldTicks;
		private final Optional<Vec3> activatorPosition;
		private final long startGameTime;
		private long releaseGameTime = NOT_RELEASED;
		/** Archivo de la animación, si es personalizada. */
		private Optional<byte[]> file = Optional.empty();

		private Entry(AnimationGroup group, ResourceLocation animation, int durationTicks, int keyTick, int loopFromTick, boolean holdAtKey,
					  int expectedHoldTicks, Optional<Vec3> activatorPosition, long startGameTime) {
			this.group = group;
			this.animation = animation;
			this.durationTicks = durationTicks;
			this.keyTick = keyTick;
			this.loopFromTick = loopFromTick;
			this.holdAtKey = holdAtKey;
			this.expectedHoldTicks = expectedHoldTicks;
			this.activatorPosition = activatorPosition;
			this.startGameTime = startGameTime;
		}

		private boolean holding() {
			return holdAtKey && releaseGameTime == NOT_RELEASED;
		}

		/** Ticks que la animación ha pasado quieta en el momento clave (0 si no hubo pausa o aún no se soltó). */
		private long heldTicks() {
			if (!holdAtKey || releaseGameTime == NOT_RELEASED) {
				return 0;
			}
			return Math.max(0, releaseGameTime - startGameTime - keyTick);
		}

		/** Tick de la animación en el que va ahora, descontando la pausa (durante un bucle de pausa, su final). */
		private long animationTick(long now) {
			long elapsed = now - startGameTime;
			return holding() ? Math.min(elapsed, keyTick) : elapsed - heldTicks();
		}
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
	static void started(ServerPlayer player, AnimationGroup group, ResourceLocation animation, int durationTicks, int keyTick,
						int loopFromTick, boolean holdAtKey, int expectedHoldTicks, Optional<Vec3> activatorPosition) {
		ACTIVE.put(player.getUUID(), new Entry(group, animation, durationTicks, keyTick, loopFromTick, holdAtKey,
				expectedHoldTicks, activatorPosition, gameTime(player.server)));
	}

	/** Guarda el archivo de la animación que acaba de empezar, para mandárselo también a quien llegue a mitad. */
	static void attachFile(ServerPlayer player, Optional<byte[]> file) {
		ACTIVE.get(player.getUUID()).file = file;
	}

	/** @return el apartado de la última animación de este jugador, si no se cortó */
	static Optional<AnimationGroup> groupOf(ServerPlayer player) {
		return Optional.ofNullable(ACTIVE.get(player.getUUID())).map(entry -> entry.group);
	}

	/** Anota que se cortó la animación de este jugador. */
	static void stopped(ServerPlayer player) {
		ACTIVE.remove(player.getUUID());
	}

	/**
	 * Anota que se soltó la pausa de este jugador.
	 *
	 * @return si había una animación en pausa que soltar
	 */
	static boolean released(ServerPlayer player) {
		Entry entry = ACTIVE.get(player.getUUID());
		if (entry == null || !entry.holding()) {
			return false;
		}
		entry.releaseGameTime = gameTime(player.server);
		return true;
	}

	private static void sendPending(MinecraftServer server) {
		long now = gameTime(server);
		for (PendingJoin join : PENDING) {
			Entry entry = ACTIVE.get(join.animatedPlayerId());
			if (entry == null) {
				continue;
			}
			long tick = entry.animationTick(now);
			if (!entry.holding() && tick >= entry.durationTicks) {
				ACTIVE.remove(join.animatedPlayerId()); // caducada
				continue;
			}
			if (Restrictions.blocksAnimations(join.viewer(), entry.group)) {
				continue;
			}
			entry.file.ifPresent(file -> MegaAnimNetworking.send(join.viewer(), new CustomAnimationPayload(entry.animation, file)));
			MegaAnimNetworking.send(join.viewer(), new AnimationGroupPayload(join.animatedPlayerId(), entry.group.id()));
			MegaAnimNetworking.send(join.viewer(), new PlayAnimationPayload(join.animatedPlayerId(), entry.animation,
					(int) tick, entry.keyTick, entry.loopFromTick, entry.holding(), entry.expectedHoldTicks,
					entry.activatorPosition));
		}
		PENDING.clear();
	}

	private static long gameTime(MinecraftServer server) {
		return server.overworld().getGameTime();
	}
}
