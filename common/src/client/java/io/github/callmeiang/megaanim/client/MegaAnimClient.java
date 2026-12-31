package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import io.github.callmeiang.megaanim.client.command.MegaAnimClientCommand;
import io.github.callmeiang.megaanim.client.effects.BattleEndEffects;
import io.github.callmeiang.megaanim.client.effects.DynamaxEffects;
import io.github.callmeiang.megaanim.client.effects.MegaKeyMomentEffects;
import io.github.callmeiang.megaanim.client.effects.MegaParticles;
import io.github.callmeiang.megaanim.client.effects.TeraEffects;
import io.github.callmeiang.megaanim.client.effects.ZMoveEffects;
import io.github.callmeiang.megaanim.client.network.ClientAnimationReceiver;
import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/** Punto de entrada del cliente. */
public final class MegaAnimClient {

	private MegaAnimClient() {
	}

	/** Lo llama el punto de entrada de cada cargador, después de {@code MegaAnimMod.initialize}. */
	public static void initialize(ClientPlatform platform) {
		ClientPlatform.use(platform);
		ClientSettings.load();
		// Apagar algo, desde un comando o desde la pantalla de ajustes, corta lo que esté en marcha.
		ClientSettings.onSwitched(MegaAnimClient::stopDisabled);
		ServerControl.register(MegaAnimClient::stopDisabled);
		AnimationGroups.register();
		AnimationPlayer.registerLayer();
		MegaParticles.register();
		MegaKeyMomentEffects.register();
		CinematicCamera.register();
		MegaAnimClientCommand.register();
		ClientAnimationReceiver.register();
		AccessoryRenderHooks.register();
		WristAccessories.register();
		TeraOrbInHand.register();
		TeraEffects.register();
		DynamaxEffects.register();
		ZMoveEffects.register();
		BattleEndEffects.register();
		CustomAnimations.register();
		BattleEndPreferences.register();
	}

	/** Corta las animaciones y la cámara en marcha que los ajustes, o el servidor, acaban de apagar. */
	private static void stopDisabled() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return; // en el menú principal no hay nada en marcha
		}
		for (AbstractClientPlayer player : client.level.players()) {
			if (!ClientSettings.animationsEnabled(AnimationGroups.of(player.getUUID()))) {
				AnimationPlayer.stop(player);
			}
		}
		AnimationGroup own = AnimationGroups.of(client.player.getUUID());
		if (!ClientSettings.animationsEnabled(own) || !ClientSettings.cameraEnabled(own)) {
			CinematicCamera.stop(); // se devuelve la vista ya
		}
	}
}
