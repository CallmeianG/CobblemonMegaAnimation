package io.github.callmeiang.megaanim.client.camera;

import io.github.callmeiang.megaanim.client.AnimationPlayer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

/**
 * Estado y reglas de la cámara cinemática: tercera persona de frente que gira despacio alrededor
 * del jugador mientras dura su animación. Quien mueve la cámara es {@code CameraMixin}.
 */
public final class CinematicCamera {

	/**
	 * Arco que recorre la cámara durante toda la animación, centrado en la cara del jugador
	 * (de -60° a +60°). Antes era una vuelta completa de 360°, demasiado rápida.
	 */
	private static final float ORBIT_DEGREES = 120.0F;

	/** Inclinación hacia abajo de la cámara. */
	private static final float PITCH_DEGREES = 12.0F;

	/** Posición de la cámara en un instante. */
	public record Orbit(float yaw, float pitch) {
	}

	private static boolean active;
	private static CameraType previousType;
	private static LocalPlayer target;
	private static ClientLevel targetLevel;
	private static float startYaw;
	private static int elapsedTicks;
	private static int durationTicks;

	private CinematicCamera() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(CinematicCamera::tick);
	}

	/** Empieza (o reinicia) el giro alrededor del jugador local. */
	public static void start(int duration) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || duration <= 0) {
			return;
		}
		// Si ya estábamos girando, la vista que hay que devolver sigue siendo la original.
		if (!active) {
			previousType = client.options.getCameraType();
		}
		client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		target = client.player;
		targetLevel = client.level;
		startYaw = client.player.getYRot();
		elapsedTicks = 0;
		durationTicks = duration;
		active = true;
	}

	/** Corta el giro y devuelve la vista anterior, salvo que el jugador la haya cambiado con F5. */
	public static void stop() {
		if (!active) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
			client.options.setCameraType(previousType);
		}
		active = false;
		target = null;
		targetLevel = null;
	}

	/** @return si la cámara debe estar girando ahora mismo */
	public static boolean isActive() {
		// Si el jugador pulsa F5, manda su elección desde el primer fotograma.
		return active && Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
	}

	/**
	 * @return orientación de la cámara en este fotograma: recorre {@link #ORBIT_DEGREES} delante del jugador,
	 *         arrancando y frenando suave
	 */
	public static Orbit orbit(float partialTick) {
		float progress = Math.min((elapsedTicks + partialTick) / durationTicks, 1.0F);
		// Curva seno de entrada y salida: sin tirones al empezar ni al terminar.
		float eased = (1.0F - (float) Math.cos(Math.PI * progress)) / 2.0F;
		// +180: mirando hacia el jugador desde delante de su cara.
		float yaw = startYaw + 180.0F - ORBIT_DEGREES / 2.0F + ORBIT_DEGREES * eased;
		return new Orbit(yaw, PITCH_DEGREES);
	}

	private static void tick(Minecraft client) {
		if (!active) {
			return;
		}
		// Muerte, desconexión, cambio de mundo o F5.
		if (client.player != target || client.level != targetLevel || !target.isAlive() || !isActive()) {
			stop();
			return;
		}
		// En pausa la animación no avanza, así que la cámara tampoco.
		if (!client.isPaused()) {
			elapsedTicks++;
		}
		// Si la animación sigue (su pausa en el momento clave duró más de lo previsto), la cámara espera
		// quieta al final de su giro hasta que acabe.
		if (elapsedTicks >= durationTicks && !AnimationPlayer.isPlaying(target)) {
			stop();
		}
	}
}
