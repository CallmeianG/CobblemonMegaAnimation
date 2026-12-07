package io.github.callmeiang.megaanim;

import io.github.callmeiang.megaanim.command.MegaAnimCommand;
import io.github.callmeiang.megaanim.detect.MegaEvolutionDetector;
import io.github.callmeiang.megaanim.detect.MixinCheck;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada común (servidor y cliente) de Cobblemon Mega Animations.
 *
 * <p>Registra la red, el comando de prueba y el detector de megas. El reproductor vive en el
 * código de cliente; el selector se añadirá en fases posteriores.</p>
 */
public final class MegaAnimMod implements ModInitializer {

	/** Identificador del mod. Debe coincidir con "id" en fabric.mod.json. */
	public static final String MOD_ID = "megaanim";

	/** Logger compartido del mod. */
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		MegaAnimNetworking.registerPayloads();
		MegaAnimCommand.register();
		MegaEvolutionDetector.register();
		// Al arrancar el servidor, para que MSD ya esté cargado y el mixin aplicado.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> MixinCheck.verify());
		LOGGER.info("Cobblemon Mega Animations cargado.");
	}
}
