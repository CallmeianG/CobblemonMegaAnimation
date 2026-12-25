package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.OmniDial;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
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
 *       el Pokémon se transforma (la animación se mantiene en la pose clave), la esfera late, atrae estrellas y sube
 *       energía alrededor del jugador ({@link ChargeEffect}).</li>
 *   <li><b>Final:</b> cuando el Pokémon cambia de forma (se suelta la pose), la esfera estalla ({@link BurstEffect}),
 *       suben las espirales y aparece el símbolo encima del jugador ({@link FinaleEffect}). Si la
 *       animación no se mantiene (por ejemplo con {@code /megaanim test}), el final llega en el tick clave.</li>
 * </ol>
 * Con AAA Particles instalado, en esos dos momentos se lanzan además los efectos Effekseer del mod, si existen
 * ({@link AaaEffects#CHARGE} y {@link AaaEffects#BURST}).
 * Se cancela si la animación se corta ({@code /megaanim desactivar}) o el jugador deja de estar cargado. Con las
 * chispas desactivadas en los ajustes no sale nada.
 */
public final class MegaKeyMomentEffects {

	/** Dónde sale la esfera si los datos no dicen dónde está el activador: delante del pecho. */
	private static final Vec3 DEFAULT_ACTIVATOR_POSITION = new Vec3(0.0, 1.2, 0.25);
	/** La esfera empieza a formarse estos ticks antes de la pose clave, con el activador casi en su sitio. */
	private static final int ORB_LEAD_TICKS = 8;
	/**
	 * Altura del centro del símbolo sobre los pies, en bloques. La cabeza acaba en 2 y el símbolo de MSD mide 1,4 de
	 * alto: así queda medio bloque libre entre los dos.
	 */
	private static final double EMBLEM_HEIGHT = 3.3;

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
		SixSevenEffects.clear();
		FINALES.clear();
	}

	/**
	 * Empieza a seguir una animación recién lanzada sobre el jugador.
	 *
	 * @param animation         la animación, para saber qué parte del cuerpo lleva el activador
	 * @param startTick         tick de la animación desde el que se ve (mayor que 0 si se llega a mitad)
	 * @param keyTick           tick del momento clave, o negativo si no tiene
	 * @param holdAtKey         si la animación se mantiene en el momento clave hasta {@link #released}
	 * @param activatorPosition dónde está el activador en la pose clave (derecha, arriba, delante, en bloques)
	 */
	public static void started(AbstractClientPlayer player, ResourceLocation animation, int startTick, int keyTick,
							   boolean holdAtKey, Optional<Vec3> activatorPosition) {
		UUID id = player.getUUID();
		Tracker previous = TRACKED.remove(id);
		if (previous != null) {
			previous.dropOrb();
		}
		SixSevenEffects.stop(id);
		if (SixSevenEffects.isJoke(animation)) {
			SixSevenEffects.started(player); // la broma del 67 lleva sus propios efectos
			return;
		}
		// Sin momento clave no hay nada que marcar; sin pausa, si ya pasó, tampoco. Con pausa, quien llega durante
		// ella aún verá la esfera y el final.
		if (keyTick < 0 || (!holdAtKey && keyTick < startTick)) {
			return;
		}
		ActivatorAnchor anchor = ActivatorAnchor.of(animation);
		Vec3 atKey = anchor == null ? null : AnimationPlayer.anchorPositionAt(animation, keyTick, anchor);
		TRACKED.put(id, new Tracker(AnimationGroups.of(id), holdAtKey, keyTick, keyTick - startTick, OmniDial.clicks(animation),
				activatorPosition.orElse(atKey != null ? atKey : DEFAULT_ACTIVATOR_POSITION),
				atKey == null ? null : anchor, atKey));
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
		SixSevenEffects.tick(client, level);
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
			tracker.dialClick(client, player, ticksToKey);
			if (ticksToKey > ORB_LEAD_TICKS) {
				continue; // el activador aún no está en su sitio
			}
			Vec3 orbPosition = activatorWorldPosition(player, tracker.currentPosition(player));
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
				if (ClientSettings.particlesEnabled(tracker.group)) {
					tracker.charge.tick(client, player.position(), orbPosition, player.getRandom());
				}
			}
		}
	}

	/** Pasa la posición del activador (relativa al jugador y a hacia dónde mira su cuerpo) al mundo. */
	private static Vec3 activatorWorldPosition(AbstractClientPlayer player, Vec3 relative) {
		return worldPosition(player, relative, 1.0F);
	}

	/** Lo mismo en una fracción del tick, para dibujar con suavidad. */
	static Vec3 worldPosition(AbstractClientPlayer player, Vec3 relative, float partialTick) {
		Vec3 feet = player.getPosition(partialTick);
		float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		// Mirando hacia yaw: delante = (-sen, 0, cos); su derecha = (-cos, 0, -sen).
		double x = feet.x - cos * relative.x - sin * relative.z;
		double z = feet.z - sin * relative.x + cos * relative.z;
		return new Vec3(x, feet.y + relative.y, z);
	}

	/** La esfera estalla, suben las dos espirales y arriba se forma el emblema. */
	private static void finish(AbstractClientPlayer player, Tracker tracker) {
		Vec3 orbPosition = activatorWorldPosition(player, tracker.currentPosition(player));
		tracker.popOrb();
		if (ClientSettings.particlesEnabled(tracker.group)) {
			finale(player, orbPosition, null);
		}
	}

	/**
	 * @param orbPosition de dónde sale el estallido
	 * @param joke        números de la broma del 67, o {@code null} en una mega normal
	 */
	static void finale(AbstractClientPlayer player, Vec3 orbPosition, SixSevenEffects.SixSevenSymbol joke) {
		AaaEffects.play(player.clientLevel, AaaEffects.BURST, orbPosition, 1.0F);
		Vec3 emblemCenter = new Vec3(player.getX(), player.getY() + EMBLEM_HEIGHT, player.getZ());
		Minecraft client = Minecraft.getInstance();
		boolean firstPerson = player == client.player && client.options.getCameraType().isFirstPerson()
				&& !CinematicCamera.isActive();
		FINALES.add(new FinaleEffect(player.position(), emblemCenter, orbPosition, !firstPerson, joke, player.getRandom()));
	}

	private static final class Tracker {
		private final AnimationGroup group;
		private final boolean holding;
		private final Vec3 activatorPosition;
		/** Parte del cuerpo a la que sigue la esfera y dónde está en la pose clave; nulos si se queda quieta. */
		private final ActivatorAnchor anchor;
		private final Vec3 anchorAtKey;
		private final ChargeEffect charge = new ChargeEffect();
		/** Tick del momento clave y ticks de los clics de la ruleta del Omniaro (vacío en los demás activadores). */
		private final int keyTick;
		private final int[] dialClicks;
		/** Ticks que faltan para la pose clave; 0 o menos = ya está en ella. */
		private int ticksToKey;
		private OrbEffect orb;
		private OrbRaysEffect rays;

		private Tracker(AnimationGroup group, boolean holding, int keyTick, int ticksToKey, int[] dialClicks, Vec3 activatorPosition,
						ActivatorAnchor anchor, Vec3 anchorAtKey) {
			this.group = group;
			this.holding = holding;
			this.keyTick = keyTick;
			this.dialClicks = dialClicks;
			this.ticksToKey = ticksToKey;
			this.activatorPosition = activatorPosition;
			this.anchor = anchor;
			this.anchorAtKey = anchorAtKey;
		}

		/**
		 * {@code activator_position} dice dónde está la esfera en la pose clave; a eso se suma lo que se haya movido
		 * desde entonces la parte del cuerpo que lleva el activador.
		 */
		private Vec3 currentPosition(AbstractClientPlayer player) {
			Vec3 now = anchor == null ? null : AnimationPlayer.anchorPosition(player, anchor);
			return now == null ? activatorPosition : activatorPosition.add(now.subtract(anchorAtKey));
		}

		/** Si en este tick la ruleta del Omniaro hace clic, chispas en el aro. */
		private void dialClick(Minecraft client, AbstractClientPlayer player, int ticksToKey) {
			int tick = keyTick - ticksToKey;
			for (int i = 0; i < dialClicks.length; i++) {
				if (dialClicks[i] == tick && ClientSettings.particlesEnabled(group)) {
					Vec3 at = activatorWorldPosition(player, currentPosition(player));
					OmniDialEffect.click(client, at, i == dialClicks.length - 1, player.getRandom());
				}
			}
		}

		/** Crea la esfera la primera vez (si las chispas están activadas) y la lleva a su sitio. */
		private void updateOrb(Minecraft client, Vec3 position) {
			if (orb == null) {
				if (!ClientSettings.particlesEnabled(group)) {
					return;
				}
				orb = new OrbEffect(client, position);
				if (client.level != null) {
					AaaEffects.play(client.level, AaaEffects.CHARGE, position, 1.0F);
				}
			}
			orb.update(client, position);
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
