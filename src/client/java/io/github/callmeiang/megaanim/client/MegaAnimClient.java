package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.client.network.ClientAnimationReceiver;
import net.fabricmc.api.ClientModInitializer;

/** Punto de entrada del cliente. */
public final class MegaAnimClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		AnimationPlayer.registerLayer();
		ClientAnimationReceiver.register();
	}
}
