package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.config.MegaAnimConfig;
import io.wispforest.owo.config.ui.ConfigScreenProviders;
import net.minecraft.client.gui.screens.Screen;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Preferencias de este cliente. Solo afectan a lo que ve este jugador.
 *
 * <p>Es la <b>única</b> clase que usa la config de owo-lib ({@code MegaAnimConfig}, generada desde
 * {@link io.github.callmeiang.megaanim.client.config.MegaAnimConfigModel}). Se guarda en
 * {@code config/megaanim-client.json5} cada vez que cambia una opción, desde los comandos o desde la pantalla.</p>
 */
public final class ClientSettings {

	private static MegaAnimConfig config;

	private ClientSettings() {
	}

	/** Lee el archivo, o lo crea con los valores por defecto. */
	public static void load() {
		config = MegaAnimConfig.createAndLoad();
	}

	public static boolean animationsEnabled() {
		return config.animations();
	}

	public static void setAnimationsEnabled(boolean enabled) {
		config.animations(enabled);
	}

	/** @return si la cámara cinemática gira alrededor de este jugador durante su animación */
	public static boolean cameraEnabled() {
		return config.cinematicCamera();
	}

	public static void setCameraEnabled(boolean enabled) {
		config.cinematicCamera(enabled);
	}

	/** @return qué toma sigue la cámara cinemática */
	public static CameraShot cameraShot() {
		CameraShot shot = config.cameraShot();
		return shot != null ? shot : CameraShot.ORBIT;
	}

	public static void setCameraShot(CameraShot shot) {
		config.cameraShot(shot);
	}

	/** @return si se ven las chispas del momento clave */
	public static boolean particlesEnabled() {
		return config.particles();
	}

	public static void setParticlesEnabled(boolean enabled) {
		config.particles(enabled);
	}

	/** Avisa cuando cambian las animaciones, desde un comando o desde la pantalla de ajustes. */
	public static void onAnimationsChanged(Consumer<Boolean> listener) {
		config.subscribeToAnimations(listener);
	}

	/** Avisa cuando cambia la cámara cinemática, desde un comando o desde la pantalla de ajustes. */
	public static void onCameraChanged(Consumer<Boolean> listener) {
		config.subscribeToCinematicCamera(listener);
	}

	/**
	 * @param parent pantalla a la que volver al cerrar los ajustes (puede ser {@code null})
	 * @return la pantalla de ajustes que genera owo; vacía si owo no la tiene registrada (no debería pasar: la
	 *         registra {@code @Modmenu} al crear la config)
	 */
	public static Optional<Screen> createScreen(Screen parent) {
		Function<Screen, ? extends Screen> factory = ConfigScreenProviders.get(MegaAnimMod.MOD_ID);
		if (factory == null) {
			MegaAnimMod.LOGGER.warn("owo-lib no tiene la pantalla de ajustes de {}", MegaAnimMod.MOD_ID);
			return Optional.empty();
		}
		return Optional.of(factory.apply(parent));
	}
}
