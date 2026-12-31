package io.github.callmeiang.megaanim.fabric.client;

import io.github.callmeiang.megaanim.client.MegaAnimClient;
import net.fabricmc.api.ClientModInitializer;

/** Punto de entrada del cliente en Fabric. */
public final class FabricClientEntry implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		MegaAnimClient.initialize(new FabricClientPlatform());
	}
}
