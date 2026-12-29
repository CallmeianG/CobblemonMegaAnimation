package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewOption;
import io.github.callmeiang.megaanim.battleend.Outcome;
import io.github.callmeiang.megaanim.client.camera.BattleEndShot;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.camera.GroupShot;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.wispforest.owo.config.ConfigWrapper;
import io.wispforest.owo.config.Option;
import io.wispforest.owo.config.ui.ConfigScreenProviders;

/**
 * Acceso a la config de {@link MegaAnimConfigModel} con owo-lib.
 *
 * <p>Escrita a mano con la API pública de owo ({@link ConfigWrapper}, {@link Option}) en lugar de generarla con su
 * procesador de anotaciones: así el editor (VS Code) la ve sin configurar nada, y el build no necesita procesador.
 * El constructor de {@link ConfigWrapper} lee las opciones del modelo, el archivo y la pantalla.</p>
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
	public final Group dynamax = new Group("dynamax");
	public final Group zMove = new Group("zMove");
	public final Group omniRing = new Group("omniRing");
	public final BattleEnd battleEnd = new BattleEnd();

	private MegaAnimConfig() {
		super(MegaAnimConfigModel.class);
	}

	/** Crea la config y la lee del archivo (o lo crea con los valores por defecto). */
	public static MegaAnimConfig createAndLoad() {
		MegaAnimConfig config = new MegaAnimConfig();
		config.load();
		// En lugar de @Modmenu en el modelo, que solo admite la pantalla de owo tal cual.
		ConfigScreenProviders.register(MegaAnimMod.MOD_ID, parent -> new MegaAnimConfigScreen(config, parent));
		return config;
	}

	/** @return el interruptor de ese apartado (el general si es {@code null}), o {@code null} si no tiene */
	public Option<Boolean> option(ViewOption option, AnimationGroup group) {
		if (group == null) {
			return pick(option, animations, cinematicCamera, particles);
		}
		return switch (group) {
			case MEGA -> mega.option(option);
			case TERA -> tera.option(option);
			case DYNAMAX -> dynamax.option(option);
			case Z_MOVE -> zMove.option(option);
			case OMNI_RING -> omniRing.option(option);
			case BATTLE_END -> pick(option, battleEnd.animations, battleEnd.cinematicCamera, battleEnd.particles);
			case OTHER -> null;
		};
	}

	private static Option<Boolean> pick(ViewOption option, Option<Boolean> animations, Option<Boolean> camera,
										Option<Boolean> effects) {
		return switch (option) {
			case ANIMATIONS -> animations;
			case CAMERA -> camera;
			case EFFECTS -> effects;
		};
	}

	/** Pone al día la pantalla de ajustes, si está abierta. */
	public void refreshScreen() {
		MegaAnimConfigScreen.refreshOpen();
	}

	/** Avisa cuando se enciende o apaga algo que puede estar en marcha: animaciones o cámara. */
	public void onSwitched(Runnable listener) {
		animations.observe(on -> listener.run());
		cinematicCamera.observe(on -> listener.run());
		battleEnd.animations.observe(on -> listener.run());
		battleEnd.cinematicCamera.observe(on -> listener.run());
		for (Group group : new Group[] {mega, tera, dynamax, zMove, omniRing}) {
			group.animations.observe(on -> listener.run());
			group.cinematicCamera.observe(on -> listener.run());
		}
	}

	/** Las opciones de {@link BattleEndOptions}. */
	public final class BattleEnd {
		public final Option<String> victory = option("victory");
		public final Option<String> defeat = option("defeat");
		public final Option<Boolean> animations = option("animations");
		public final Option<Boolean> customFromOthers = option("customFromOthers");
		public final Option<Boolean> cinematicCamera = option("cinematicCamera");
		public final Option<BattleEndShot> cameraShot = option("cameraShot");
		public final Option<Boolean> particles = option("particles");

		private BattleEnd() {
		}

		private static final String NAME = "battleEnd";

		private <T> Option<T> option(String key) {
			return optionForKey(new Option.Key(new String[] {NAME, key}));
		}

		public Option<String> choice(Outcome outcome) {
			return outcome == Outcome.VICTORY ? victory : defeat;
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

		private Option<Boolean> option(ViewOption option) {
			return pick(option, animations, cinematicCamera, particles);
		}
	}
}
