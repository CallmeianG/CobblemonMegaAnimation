package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.client.command.MegaAnimClientCommand;
import io.github.callmeiang.megaanim.client.effects.MegaKeyMomentEffects;
import io.github.callmeiang.megaanim.client.effects.MegaParticles;
import io.github.callmeiang.megaanim.client.network.ClientAnimationReceiver;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

/** Punto de entrada del cliente. */
public final class MegaAnimClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		// Apagar algo, desde un comando o desde la pantalla de ajustes, corta lo que esté en marcha.
		ClientSettings.onAnimationsChanged(enabled -> {
			if (!enabled) {
				stopAllAnimations();
			}
		});
		ClientSettings.onCameraChanged(enabled -> {
			if (!enabled) {
				CinematicCamera.stop(); // si estaba girando, se devuelve la vista ya
			}
		});
		AnimationPlayer.registerLayer();
		MegaParticles.register();
		MegaKeyMomentEffects.register();
		CinematicCamera.register();
		MegaAnimClientCommand.register();
		ClientAnimationReceiver.register();
		OmniRingSpin.register();
	}

	private static void stopAllAnimations() {
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null) { // en el menú principal no hay nada en marcha
			for (AbstractClientPlayer player : level.players()) {
				AnimationPlayer.stop(player);
			}
		}
		CinematicCamera.stop();
	}
}
