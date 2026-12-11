package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Efectos de luz de la mega, en cada cliente que ve la animación. No necesita paquetes propios: sigue los de la
 * animación.
 *
 * <ol>
 *   <li><b>Esfera:</b> poco antes de la pose clave se forma una esfera de luz en el activador
 *       ({@code activator_position}), como en los juegos, y empieza a lanzar rayos ({@link OrbRaysEffect}). Mientras
 *       el Pokémon se transforma (la animación se mantiene en la pose clave), la esfera late y atrae chispas.</li>
 *   <li><b>Final:</b> cuando el Pokémon cambia de forma (se suelta la pose), la esfera estalla en chispas con una onda
 *       expansiva, suben las espirales y aparece el emblema encima del jugador ({@link FinaleEffect}). Si la
 *       animación no se mantiene (por ejemplo con {@code /megaanim test}), el final llega en el tick clave.</li>
 * </ol>
 * Se cancela si la animación se corta ({@code /megaanim desactivar}) o el jugador deja de estar cargado. Con las
 * chispas desactivadas en los ajustes no sale nada.
 */
public final class MegaKeyMomentEffects {

	/** Dónde sale la esfera si los datos no dicen dónde está el activador: delante del pecho. */
	private static final Vec3 DEFAULT_ACTIVATOR_POSITION = new Vec3(0.0, 1.2, 0.25);
	/** La esfera empieza a formarse estos ticks antes de la pose clave, con el activador casi en su sitio. */
	private static final int ORB_LEAD_TICKS = 8;
	/** Altura del centro del emblema sobre los pies, en bloques (la cabeza acaba en 2). */
	private static final double EMBLEM_HEIGHT = 2.65;

	/** Chispas atraídas por la esfera en cada tick de la espera. */
	private static final int CHARGE_SPARKS_PER_TICK = 2;
	private static final double CHARGE_RADIUS = 0.9;

	private static final int BURST_SPARKS = 40;
	private static final int BURST_RISING_SPARKS = 14;

	private static final Map<UUID, Tracker> TRACKED = new HashMap<>();
	/** Finales (espirales y emblema) en marcha; siguen aunque la animación ya haya acabado. */
	private static final List<FinaleEffect> FINALES = new ArrayList<>();

	private MegaKeyMomentEffects() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(MegaKeyMomentEffects::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
	}

	/** Al salir del mundo: las partículas ya no existen, solo se olvidan. */
	private static void clear() {
		TRACKED.clear();
		FINALES.clear();
	}

	/**
	 * Empieza a seguir una animación recién lanzada sobre el jugador.
	 *
	 * @param startTick         tick de la animación desde el que se ve (mayor que 0 si se llega a mitad)
	 * @param keyTick           tick del momento clave, o negativo si no tiene
	 * @param holdAtKey         si la animación se mantiene en el momento clave hasta {@link #released}
	 * @param activatorPosition dónde está el activador en la pose clave (derecha, arriba, delante, en bloques)
	 */
	public static void started(AbstractClientPlayer player, int startTick, int keyTick, boolean holdAtKey,
							   Optional<Vec3> activatorPosition) {
		UUID id = player.getUUID();
		Tracker previous = TRACKED.remove(id);
		if (previous != null) {
			previous.dropOrb();
		}
		// Sin momento clave no hay nada que marcar; sin pausa, si ya pasó, tampoco. Con pausa, quien llega durante
		// ella aún verá la esfera y el final.
		if (keyTick < 0 || (!holdAtKey && keyTick < startTick)) {
			return;
		}
		TRACKED.put(id, new Tracker(holdAtKey, keyTick - startTick,
				activatorPosition.orElse(DEFAULT_ACTIVATOR_POSITION)));
	}

	/** El Pokémon cambió de forma: final (estallido y emblema), si el jugador estaba esperándolo. */
	public static void released(AbstractClientPlayer player) {
		Tracker tracker = TRACKED.remove(player.getUUID());
		if (tracker != null && tracker.holding) {
			finish(player, tracker);
		}
	}

	private static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) {
			clear();
			return;
		}
		if (client.isPaused()) {
			return;
		}
		FINALES.removeIf(finale -> !finale.tick(client));
		Iterator<Map.Entry<UUID, Tracker>> it = TRACKED.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Tracker> entry = it.next();
			Tracker tracker = entry.getValue();
			if (!(level.getPlayerByUUID(entry.getKey()) instanceof AbstractClientPlayer player)
					|| !AnimationPlayer.isPlaying(player)) {
				tracker.dropOrb();
				it.remove();
				continue;
			}
			int ticksToKey = tracker.ticksToKey--;
			if (ticksToKey > ORB_LEAD_TICKS) {
				continue; // el activador aún no está en su sitio
			}
			Vec3 orbPosition = activatorWorldPosition(player, tracker.activatorPosition);
			tracker.updateOrb(client, orbPosition);
			// Los rayos salen desde que se forma la esfera: así también se ven sin pausa (/megaanim test).
			tracker.updateRays(client, orbPosition, player.getRandom());
			if (ticksToKey > 0) {
				continue; // la esfera se va formando
			}
			if (!tracker.holding) {
				finish(player, tracker);
				it.remove();
			} else {
				for (int i = 0; i < CHARGE_SPARKS_PER_TICK; i++) {
					charge(player, orbPosition);
				}
			}
		}
	}

	/** Pasa la posición del activador (relativa al jugador y a hacia dónde mira su cuerpo) al mundo. */
	private static Vec3 activatorWorldPosition(AbstractClientPlayer player, Vec3 relative) {
		float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		// Mirando hacia yaw: delante = (-sen, 0, cos); su derecha = (-cos, 0, -sen).
		double x = player.getX() - cos * relative.x - sin * relative.z;
		double z = player.getZ() - sin * relative.x + cos * relative.z;
		return new Vec3(x, player.getY() + relative.y, z);
	}

	/** La esfera estalla, suben las dos espirales y arriba se forma el emblema. */
	private static void finish(AbstractClientPlayer player, Tracker tracker) {
		Vec3 orbPosition = activatorWorldPosition(player, tracker.activatorPosition);
		tracker.popOrb();
		if (!ClientSettings.particlesEnabled()) {
			return;
		}
		burst(player, orbPosition);
		Vec3 emblemCenter = new Vec3(player.getX(), player.getY() + EMBLEM_HEIGHT, player.getZ());
		FINALES.add(new FinaleEffect(Minecraft.getInstance(), player.position(), emblemCenter, orbPosition,
				player.yBodyRot, player.getRandom()));
	}

	/** Una chispa en una esfera alrededor del activador que va hacia él, girando un poco. */
	private static void charge(AbstractClientPlayer player, Vec3 orb) {
		if (!ClientSettings.particlesEnabled()) {
			return;
		}
		RandomSource random = player.getRandom();
		// Dirección al azar (repartida por toda la esfera).
		double yaw = random.nextDouble() * Math.PI * 2.0;
		double pitch = Math.asin(random.nextDouble() * 2.0 - 1.0);
		double dx = Math.cos(pitch) * Math.cos(yaw);
		double dy = Math.sin(pitch);
		double dz = Math.cos(pitch) * Math.sin(yaw);
		double inward = -0.09;
		double swirl = 0.03;
		player.level().addParticle(MegaParticles.MEGA_SPARK,
				orb.x + dx * CHARGE_RADIUS, orb.y + dy * CHARGE_RADIUS, orb.z + dz * CHARGE_RADIUS,
				dx * inward - dz * swirl, dy * inward, dz * inward + dx * swirl);
	}

	/** Chispas en todas direcciones desde la esfera, más unas cuantas que salen hacia arriba. */
	private static void burst(AbstractClientPlayer player, Vec3 from) {
		RandomSource random = player.getRandom();
		for (int i = 0; i < BURST_SPARKS; i++) {
			double angle = Math.PI * 2.0 * i / BURST_SPARKS + random.nextDouble() * 0.2;
			double speed = 0.10 + random.nextDouble() * 0.08;
			player.level().addParticle(MegaParticles.MEGA_SPARK, from.x, from.y, from.z,
					Math.cos(angle) * speed, 0.02 + random.nextDouble() * 0.10, Math.sin(angle) * speed);
		}
		for (int i = 0; i < BURST_RISING_SPARKS; i++) {
			player.level().addParticle(MegaParticles.MEGA_SPARK, from.x, from.y, from.z,
					(random.nextDouble() - 0.5) * 0.06, 0.20 + random.nextDouble() * 0.12, (random.nextDouble() - 0.5) * 0.06);
		}
	}

	private static final class Tracker {
		private final boolean holding;
		private final Vec3 activatorPosition;
		/** Ticks que faltan para la pose clave; 0 o menos = ya está en ella. */
		private int ticksToKey;
		private OrbEffect orb;
		private OrbRaysEffect rays;

		private Tracker(boolean holding, int ticksToKey, Vec3 activatorPosition) {
			this.holding = holding;
			this.ticksToKey = ticksToKey;
			this.activatorPosition = activatorPosition;
		}

		/** Crea la esfera la primera vez (si las chispas están activadas) y la lleva a su sitio. */
		private void updateOrb(Minecraft client, Vec3 position) {
			if (orb == null) {
				if (!ClientSettings.particlesEnabled()) {
					return;
				}
				orb = new OrbEffect(client, position);
			}
			orb.update(position);
		}

		/** Rayos que salen de la esfera mientras espera al Pokémon (solo si la esfera existe). */
		private void updateRays(Minecraft client, Vec3 position, RandomSource random) {
			if (orb == null) {
				return;
			}
			if (rays == null) {
				rays = new OrbRaysEffect(random);
			}
			rays.update(client, position);
		}

		private void popOrb() {
			stopRays();
			if (orb != null) {
				orb.pop();
				orb = null;
			}
		}

		/** Se corta sin final: la esfera se apaga donde está, sin chispas ni emblema. */
		private void dropOrb() {
			stopRays();
			if (orb != null) {
				orb.drop();
				orb = null;
			}
		}

		private void stopRays() {
			if (rays != null) {
				rays.stop();
				rays = null;
			}
		}
	}
}
