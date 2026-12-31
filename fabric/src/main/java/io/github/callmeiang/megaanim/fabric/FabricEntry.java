package io.github.callmeiang.megaanim.fabric;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.api.ModInitializer;

/** Punto de entrada común (servidor y cliente) en Fabric. */
public final class FabricEntry implements ModInitializer {

	@Override
	public void onInitialize() {
		MegaAnimMod.initialize(new FabricPlatform());
	}
}
