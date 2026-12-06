package io.github.callmeiang.megaanim;

import io.github.callmeiang.megaanim.command.MegaAnimCommand;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada común (servidor y cliente) de Cobblemon Mega Animations.
 *
 * <p>Registra la red y el comando de prueba. El reproductor vive en el código de cliente;
 * el detector y el selector se añadirán en fases posteriores.</p>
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
		LOGGER.info("Cobblemon Mega Animations cargado.");
	}
}
