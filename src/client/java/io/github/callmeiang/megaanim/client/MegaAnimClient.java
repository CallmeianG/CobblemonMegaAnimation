package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.client.command.MegaAnimClientCommand;
import io.github.callmeiang.megaanim.client.network.ClientAnimationReceiver;
import net.fabricmc.api.ClientModInitializer;

/** Punto de entrada del cliente. */
public final class MegaAnimClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		AnimationPlayer.registerLayer();
		CinematicCamera.register();
		MegaAnimClientCommand.register();
		ClientAnimationReceiver.register();
	}
}
