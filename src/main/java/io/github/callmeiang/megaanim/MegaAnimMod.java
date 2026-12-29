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
import io.github.callmeiang.megaanim.selector.ActivatorAnimationLoader;
import io.github.callmeiang.megaanim.selector.AnimationDice;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada común (servidor y cliente) de Cobblemon Mega Animations.
 *
 * <p>Registra la red, la prueba de {@code /megaanim test}, el detector de megas y la carga de las animaciones por
 * activador. El reproductor vive en el código de cliente.</p>
 */
public final class MegaAnimMod implements ModInitializer {

	/** Identificador del mod. Debe coincidir con "id" en fabric.mod.json. */
	public static final String MOD_ID = "megaanim";

	/** Logger compartido del mod. */
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		MegaAnimNetworking.register();
		AnimationDice.register();
		TestAnimationHandler.register();
		ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new ActivatorAnimationLoader());
		MegaEvolutionDetector.register();
		TeraDetector.register();
		DynamaxDetector.register();
		ZMoveDetector.register();
		BattleEndChoices.register();
		BattleEndDetector.register();
		PlayerSettings.register();
		AdminCommand.register();
		// Al arrancar el servidor, para que MSD ya esté cargado y el mixin aplicado.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> MixinCheck.verify());
		LOGGER.info("Cobblemon Mega Animations cargado.");
	}
}
