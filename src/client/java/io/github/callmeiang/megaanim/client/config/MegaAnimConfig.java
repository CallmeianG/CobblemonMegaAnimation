package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.camera.GroupShot;
import io.wispforest.owo.config.ConfigWrapper;
import io.wispforest.owo.config.Option;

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
	public final Option<Boolean> animations = optionForKey(new Option.Key("animations"));
	public final Option<Boolean> cinematicCamera = optionForKey(new Option.Key("cinematicCamera"));
	public final Option<CameraShot> cameraShot = optionForKey(new Option.Key("cameraShot"));
	public final Option<Boolean> particles = optionForKey(new Option.Key("particles"));

	public final Group mega = new Group("mega");
	public final Group tera = new Group("tera");
	public final Group omniRing = new Group("omniRing");

	private MegaAnimConfig() {
		super(MegaAnimConfigModel.class);
	}

	/** Crea la config y la lee del archivo (o lo crea con los valores por defecto). */
	public static MegaAnimConfig createAndLoad() {
		MegaAnimConfig config = new MegaAnimConfig();
		config.load();
		return config;
	}

	/** Avisa cuando se enciende o apaga algo que puede estar en marcha: animaciones o cámara. */
	public void onSwitched(Runnable listener) {
		animations.observe(on -> listener.run());
		cinematicCamera.observe(on -> listener.run());
		for (Group group : new Group[] {mega, tera, omniRing}) {
			group.animations.observe(on -> listener.run());
			group.cinematicCamera.observe(on -> listener.run());
		}
	}

	/** Las opciones de un apartado ({@link MegaAnimConfigModel.Group}). */
	public final class Group {
		public final Option<Boolean> animations;
		public final Option<Boolean> cinematicCamera;
		public final Option<GroupShot> cameraShot;
		public final Option<Boolean> particles;

		private Group(String name) {
			animations = optionForKey(new Option.Key(new String[] {name, "animations"}));
			cinematicCamera = optionForKey(new Option.Key(new String[] {name, "cinematicCamera"}));
			cameraShot = optionForKey(new Option.Key(new String[] {name, "cameraShot"}));
			particles = optionForKey(new Option.Key(new String[] {name, "particles"}));
		}
	}
}
