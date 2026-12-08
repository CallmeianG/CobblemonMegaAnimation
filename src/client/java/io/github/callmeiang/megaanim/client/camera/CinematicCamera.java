package io.github.callmeiang.megaanim.client.camera;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

/**
 * Estado y reglas de la cámara cinemática: tercera persona de frente que da una vuelta alrededor
 * del jugador mientras dura su animación. Quien mueve la cámara es {@code CameraMixin}.
 */
public final class CinematicCamera {

	private static final float FULL_TURN_DEGREES = 360.0F;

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

	/** @return orientación de la cámara en este fotograma: empieza de frente y da una vuelta completa */
	public static Orbit orbit(float partialTick) {
		float progress = Math.min((elapsedTicks + partialTick) / durationTicks, 1.0F);
		// +180: mirando hacia el jugador desde delante de su cara.
		return new Orbit(startYaw + 180.0F + FULL_TURN_DEGREES * progress, PITCH_DEGREES);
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
		if (!client.isPaused() && ++elapsedTicks >= durationTicks) {
			stop();
		}
	}
}
