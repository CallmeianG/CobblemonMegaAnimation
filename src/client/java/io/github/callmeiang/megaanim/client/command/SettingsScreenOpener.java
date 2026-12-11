package io.github.callmeiang.megaanim.client.command;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ClientSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

/**
 * Abre la pantalla de ajustes pedida con {@code /megaanim config}.
 *
 * <p>El comando se ejecuta con el chat aún abierto, y el chat se cierra justo después: abrir la pantalla en ese
 * momento haría que el cierre del chat la tapara. Por eso aquí se espera, tick a tick, a que el chat ya no esté
 * (como mucho {@link #MAX_WAIT_TICKS}), y entonces se abre.</p>
 */
final class SettingsScreenOpener {

	private static final int MAX_WAIT_TICKS = 20;

	/** Ticks esperando a que se cierre el chat, o -1 si no hay nada pendiente. */
	private static int waitingTicks = -1;

	private SettingsScreenOpener() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SettingsScreenOpener::tick);
	}

	static void request() {
		waitingTicks = 0;
	}

	private static void tick(Minecraft client) {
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
