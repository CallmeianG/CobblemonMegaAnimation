package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewOption;
import io.github.callmeiang.megaanim.admin.ViewSetting;
import io.github.callmeiang.megaanim.battleend.BattleEndChoices;
import io.github.callmeiang.megaanim.battleend.Outcome;
import io.github.callmeiang.megaanim.client.camera.BattleEndShot;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.camera.GroupShot;
import io.github.callmeiang.megaanim.client.config.BattleEndOptions;
import io.github.callmeiang.megaanim.client.config.MegaAnimConfig;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.wispforest.owo.config.Option;
import io.wispforest.owo.config.ui.ConfigScreenProviders;
import net.minecraft.client.gui.screens.Screen;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Preferencias de este cliente. Solo afectan a lo que ve este jugador.
 *
 * <p>Hay ajustes generales y uno por apartado ({@link AnimationGroup}): algo se ve si está encendido en los dos. Los
 * métodos con apartado dicen el resultado final; los que no lo tienen, solo el ajuste general. Lo que restringe el
 * servidor ({@link ServerControl}) cuenta como apagado, pero no cambia lo guardado.</p>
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

	/** @return los ajustes del apartado, o {@code null} si solo tiene los generales o tiene los suyos ({@code battleEnd}) */
	private static MegaAnimConfig.Group options(AnimationGroup group) {
		return switch (group) {
			case MEGA -> config.mega;
			case TERA -> config.tera;
			case DYNAMAX -> config.dynamax;
			case Z_MOVE -> config.zMove;
			case OMNI_RING -> config.omniRing;
			case BATTLE_END, OTHER -> null;
		};
	}

	/** @return si está encendido, tanto en general como en el apartado, y el servidor no lo restringe */
	private static boolean enabled(ViewOption option, AnimationGroup group) {
		return config.option(option, null).value() && !ServerControl.restricts(option, group)
				&& (group == null || config.option(option, group) == null || config.option(option, group).value());
	}

	/** Enciende o apaga un ajuste concreto. Los que esta versión no tenga se ignoran. */
	static void set(ViewSetting setting, boolean enabled) {
		Option<Boolean> option = config.option(setting.option(), setting.group());
		if (option != null) {
			option.set(enabled);
		}
	}

	/** @return los ajustes que este jugador tiene apagados, sin contar lo que restrinja el servidor */
	static Set<ViewSetting> switchedOff() {
		Set<ViewSetting> off = new HashSet<>();
		for (ViewSetting setting : ViewSetting.all()) {
			Option<Boolean> option = config.option(setting.option(), setting.group());
			if (option != null && !option.value()) {
				off.add(setting);
			}
		}
		return off;
	}

	/** Avisa cuando se enciende o apaga cualquiera de esos ajustes. */
	static void onChanged(Runnable listener) {
		for (ViewSetting setting : ViewSetting.all()) {
			Option<Boolean> option = config.option(setting.option(), setting.group());
			if (option != null) {
				option.observe(on -> listener.run());
			}
		}
	}

	/** Pone al día la pantalla de ajustes, si está abierta, con lo que acaba de cambiar el servidor. */
	static void refreshScreen() {
		config.refreshScreen();
	}

	public static boolean animationsEnabled() {
		return enabled(ViewOption.ANIMATIONS, null);
	}

	public static boolean animationsEnabled(AnimationGroup group) {
		return enabled(ViewOption.ANIMATIONS, group);
	}

	public static void setAnimationsEnabled(boolean enabled) {
		config.animations.set(enabled);
	}

	public static boolean cameraEnabled() {
		return enabled(ViewOption.CAMERA, null);
	}

	/** @return si la cámara cinemática se mueve durante la animación de este jugador */
	public static boolean cameraEnabled(AnimationGroup group) {
		return enabled(ViewOption.CAMERA, group);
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
		return enabled(ViewOption.EFFECTS, null);
	}

	/** @return si se ven las chispas y los demás efectos de luz */
	public static boolean particlesEnabled(AnimationGroup group) {
		return enabled(ViewOption.EFFECTS, group);
	}

	// ---- Victorias y derrotas entre jugadores

	/** @return qué toma sigue la cámara */
	public static BattleEndShot battleEndShot() {
		BattleEndShot shot = config.battleEnd.cameraShot.value();
		return shot != null ? shot : BattleEndShot.OWN;
	}

	/** @return la animación elegida para este jugador ({@link BattleEndOptions}) */
	public static String battleEndChoice(Outcome outcome) {
		String choice = config.battleEnd.choice(outcome).value();
		return choice != null ? choice : BattleEndChoices.RANDOM;
	}

	public static void setBattleEndChoice(Outcome outcome, String choice) {
		config.battleEnd.choice(outcome).set(choice);
	}

	/** Avisa cuando este jugador elige otra animación para ese resultado. */
	public static void onBattleEndChoice(Consumer<Outcome> listener) {
		for (Outcome outcome : Outcome.values()) {
			config.battleEnd.choice(outcome).observe(choice -> listener.accept(outcome));
		}
	}

	/** @return si se ven las animaciones personalizadas de los demás jugadores */
	public static boolean customFromOthers() {
		return config.battleEnd.customFromOthers.value();
	}

	/** Avisa cuando se encienden o apagan animaciones o cámara, desde un comando o desde la pantalla de ajustes. */
	public static void onSwitched(Runnable listener) {
		config.onSwitched(listener);
	}

	/**
	 * @param parent pantalla a la que volver al cerrar los ajustes (puede ser {@code null})
	 * @return la pantalla de ajustes que genera owo; vacía si owo no la tiene registrada (no debería pasar: la
	 *         registra {@code MegaAnimConfig} al crearse)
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
