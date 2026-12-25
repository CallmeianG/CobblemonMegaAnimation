package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.camera.GroupShot;
import io.github.callmeiang.megaanim.client.config.MegaAnimConfig;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.wispforest.owo.config.ui.ConfigScreenProviders;
import net.minecraft.client.gui.screens.Screen;

import java.util.Optional;
import java.util.function.Function;

/**
 * Preferencias de este cliente. Solo afectan a lo que ve este jugador.
 *
 * <p>Hay ajustes generales y uno por apartado ({@link AnimationGroup}): algo se ve si está encendido en los dos. Los
 * métodos con apartado dicen el resultado final; los que no lo tienen, solo el ajuste general.</p>
 *
 * <p>Es la <b>única</b> clase que usa la config de owo-lib ({@code MegaAnimConfig}, sobre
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

	/** @return los ajustes del apartado, o {@code null} si solo tiene los generales */
	private static MegaAnimConfig.Group options(AnimationGroup group) {
		return switch (group) {
			case MEGA -> config.mega;
			case TERA -> config.tera;
			case OMNI_RING -> config.omniRing;
			case OTHER -> null;
		};
	}

	public static boolean animationsEnabled() {
		return config.animations.value();
	}

	public static boolean animationsEnabled(AnimationGroup group) {
		MegaAnimConfig.Group options = options(group);
		return animationsEnabled() && (options == null || options.animations.value());
	}

	public static void setAnimationsEnabled(boolean enabled) {
		config.animations.set(enabled);
	}

	public static boolean cameraEnabled() {
		return config.cinematicCamera.value();
	}

	/** @return si la cámara cinemática se mueve durante la animación de este jugador */
	public static boolean cameraEnabled(AnimationGroup group) {
		MegaAnimConfig.Group options = options(group);
		return cameraEnabled() && (options == null || options.cinematicCamera.value());
	}

	public static void setCameraEnabled(boolean enabled) {
		config.cinematicCamera.set(enabled);
	}

	public static CameraShot cameraShot() {
		CameraShot shot = config.cameraShot.value();
		return shot != null ? shot : CameraShot.ORBIT;
	}

	/** @return qué toma sigue la cámara cinemática */
	public static CameraShot cameraShot(AnimationGroup group) {
		MegaAnimConfig.Group options = options(group);
		GroupShot shot = options == null ? null : options.cameraShot.value();
		return shot == null ? cameraShot() : shot.or(cameraShot());
	}

	public static void setCameraShot(CameraShot shot) {
		config.cameraShot.set(shot);
	}

	public static boolean particlesEnabled() {
		return config.particles.value();
	}

	/** @return si se ven las chispas y los demás efectos de luz */
	public static boolean particlesEnabled(AnimationGroup group) {
		MegaAnimConfig.Group options = options(group);
		return particlesEnabled() && (options == null || options.particles.value());
	}

	/** Avisa cuando se encienden o apagan animaciones o cámara, desde un comando o desde la pantalla de ajustes. */
	public static void onSwitched(Runnable listener) {
		config.onSwitched(listener);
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
