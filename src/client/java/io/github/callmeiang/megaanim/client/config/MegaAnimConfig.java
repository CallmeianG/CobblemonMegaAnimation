package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.wispforest.owo.config.ConfigWrapper;
import io.wispforest.owo.config.Option;

import java.util.function.Consumer;

/**
 * Acceso a la config de {@link MegaAnimConfigModel} con owo-lib.
 *
 * <p>Escrita a mano con la API pública de owo ({@link ConfigWrapper}, {@link Option}) en lugar de generarla con su
 * procesador de anotaciones: así el editor (VS Code) la ve sin configurar nada, y el build no necesita procesador.
 * El constructor de {@link ConfigWrapper} lee las opciones del modelo, el archivo y la pantalla ({@code @Modmenu}).</p>
 *
 * <p>Cada opción guarda el archivo al cambiar ({@code saveOnModification} de {@code @Config}).</p>
 */
public final class MegaAnimConfig extends ConfigWrapper<MegaAnimConfigModel> {

	// Se inicializan después del constructor de ConfigWrapper, que ya ha creado las opciones.
	private final Option<Boolean> animations = optionForKey(new Option.Key("animations"));
	private final Option<Boolean> cinematicCamera = optionForKey(new Option.Key("cinematicCamera"));
	private final Option<CameraShot> cameraShot = optionForKey(new Option.Key("cameraShot"));
	private final Option<Boolean> particles = optionForKey(new Option.Key("particles"));

	private MegaAnimConfig() {
		super(MegaAnimConfigModel.class);
	}

	/** Crea la config y la lee del archivo (o lo crea con los valores por defecto). */
	public static MegaAnimConfig createAndLoad() {
		MegaAnimConfig config = new MegaAnimConfig();
		config.load();
		return config;
	}

	public boolean animations() {
		return animations.value();
	}

	public void animations(boolean value) {
		animations.set(value);
	}

	public void subscribeToAnimations(Consumer<Boolean> listener) {
		animations.observe(listener);
	}

	public boolean cinematicCamera() {
		return cinematicCamera.value();
	}

	public void cinematicCamera(boolean value) {
		cinematicCamera.set(value);
	}

	public void subscribeToCinematicCamera(Consumer<Boolean> listener) {
		cinematicCamera.observe(listener);
	}

	public CameraShot cameraShot() {
		return cameraShot.value();
	}

	public void cameraShot(CameraShot value) {
		cameraShot.set(value);
	}

	public boolean particles() {
		return particles.value();
	}

	public void particles(boolean value) {
		particles.set(value);
	}
}
