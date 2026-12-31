package io.github.callmeiang.megaanim;

import io.github.callmeiang.megaanim.admin.AdminCommand;
import io.github.callmeiang.megaanim.admin.PlayerSettings;
import io.github.callmeiang.megaanim.battleend.BattleEndChoices;
import io.github.callmeiang.megaanim.battleend.BattleEndDetector;
import io.github.callmeiang.megaanim.command.TestAnimationHandler;
import io.github.callmeiang.megaanim.detect.DynamaxDetector;
import io.github.callmeiang.megaanim.detect.MegaEvolutionDetector;
import io.github.callmeiang.megaanim.detect.MixinCheck;
import io.github.callmeiang.megaanim.detect.TeraDetector;
import io.github.callmeiang.megaanim.detect.ZMoveDetector;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.platform.Platform;
import io.github.callmeiang.megaanim.selector.ActivatorAnimationLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada común (servidor y cliente) de Cobblemon Mega Animations.
 *
 * <p>Registra la red, la prueba de {@code /megaanim test}, el detector de megas y la carga de las animaciones por
 * activador. El reproductor vive en el código de cliente.</p>
 */
public final class MegaAnimMod {

	/** Identificador del mod. Debe coincidir con el de fabric.mod.json y neoforge.mods.toml. */
	public static final String MOD_ID = "megaanim";

	/** Logger compartido del mod. */
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private MegaAnimMod() {
	}

	/** Lo llama el punto de entrada de cada cargador. */
	public static void initialize(Platform platform) {
		Platform.use(platform);
		MegaAnimNetworking.register();
		TestAnimationHandler.register();
		platform.registerDataLoader(ActivatorAnimationLoader.ID, new ActivatorAnimationLoader());
		MegaEvolutionDetector.register();
		TeraDetector.register();
		DynamaxDetector.register();
		ZMoveDetector.register();
		BattleEndChoices.register();
		BattleEndDetector.register();
		PlayerSettings.register();
		AdminCommand.register();
		// Al arrancar el servidor, para que MSD ya esté cargado y el mixin aplicado.
		Platform.get().onServerStarted(server -> MixinCheck.verify());
		LOGGER.info("Cobblemon Mega Animations cargado.");
	}
}
