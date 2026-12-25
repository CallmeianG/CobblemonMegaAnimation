package io.github.callmeiang.megaanim.client.command;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ClientSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

/**
 * Abre la pantalla de ajustes: con su tecla (para todos los jugadores; se cambia en Controles) o con
 * {@code /megaanim config} (operadores).
 *
 * <p>El comando se ejecuta con el chat aún abierto, y el chat se cierra justo después: abrir la pantalla en ese
 * momento haría que el cierre del chat la tapara. Por eso aquí se espera, tick a tick, a que el chat ya no esté
 * (como mucho {@link #MAX_WAIT_TICKS}), y entonces se abre.</p>
 */
final class SettingsScreenOpener {

	private static final KeyMapping KEY = new KeyMapping("key.megaanim.settings", InputConstants.KEY_K,
			"key.categories.megaanim");
	private static final int MAX_WAIT_TICKS = 20;

	/** Ticks esperando a que se cierre el chat, o -1 si no hay nada pendiente. */
	private static int waitingTicks = -1;

	private SettingsScreenOpener() {
	}

	static void register() {
		KeyBindingHelper.registerKeyBinding(KEY);
		ClientTickEvents.END_CLIENT_TICK.register(SettingsScreenOpener::tick);
	}

	static void request() {
		waitingTicks = 0;
	}

	private static void tick(Minecraft client) {
		while (KEY.consumeClick()) {
			if (client.screen == null) {
				request();
			}
		}
		if (waitingTicks < 0) {
			return;
		}
		if (client.screen instanceof ChatScreen && ++waitingTicks < MAX_WAIT_TICKS) {
			return;
		}
		waitingTicks = -1;
		ClientSettings.createScreen(client.screen).ifPresentOrElse(client::setScreen, () -> {
			if (client.player != null) {
				client.player.displayClientMessage(Component.translatable("megaanim.command.config.unavailable"), false);
			}
		});
		MegaAnimMod.LOGGER.debug("Pantalla de ajustes abierta");
	}
}
