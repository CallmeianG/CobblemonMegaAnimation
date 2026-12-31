package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewOption;
import io.github.callmeiang.megaanim.admin.ViewSetting;
import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import io.github.callmeiang.megaanim.network.ChangeSettingsPayload;
import io.github.callmeiang.megaanim.network.RestrictionsPayload;
import io.github.callmeiang.megaanim.network.SettingsReportPayload;
import io.github.callmeiang.megaanim.platform.Platform;
import io.github.callmeiang.megaanim.selector.AnimationGroup;

import java.util.Set;

/**
 * La parte del cliente de {@code /megaadmin}: aplica lo que cambian o restringen los operadores del servidor y le cuenta
 * al servidor qué tiene encendido y apagado este jugador.
 *
 * <p>Las restricciones no tocan los ajustes guardados: valen solo en ese servidor y se olvidan al salir.</p>
 */
public final class ServerControl {

	private static Set<ViewSetting> restrictions = Set.of();
	/** Hay ajustes sin contar. Se mandan una vez por tick como mucho: cerrar el menú puede cambiar varios a la vez. */
	private static boolean reportPending;

	private ServerControl() {
	}

	/** @param restrictionsChanged corta lo que esté en marcha y ya no se deba ver */
	static void register(Runnable restrictionsChanged) {
		ClientPlatform.get().receive(RestrictionsPayload.TYPE, payload -> {
			restrictions = Set.copyOf(payload.blocked());
			ClientSettings.refreshScreen();
			restrictionsChanged.run();
		});
		ClientPlatform.get().receive(ChangeSettingsPayload.TYPE, payload -> {
			payload.settings().forEach(setting -> ClientSettings.set(setting, payload.enabled()));
			ClientSettings.refreshScreen();
			reportPending = true; // aunque no haya cambiado nada
		});
		ClientPlatform.get().onJoin(() -> reportPending = true);
		ClientPlatform.get().onDisconnect(() -> restrictions = Set.of());
		ClientSettings.onChanged(() -> reportPending = true);
		ClientPlatform.get().onTickEnd(client -> {
			if (reportPending && client.getConnection() != null) {
				reportPending = false;
				report();
			}
		});
	}

	/** @param group apartado, o {@code null} para el ajuste general */
	public static boolean restricts(ViewOption option, AnimationGroup group) {
		return ViewSetting.restricts(restrictions, option, group);
	}

	private static void report() {
		if (!ClientPlatform.get().canSend(SettingsReportPayload.TYPE)) {
			return; // el servidor no tiene el mod, o es una versión anterior
		}
		ClientPlatform.get().send(new SettingsReportPayload(Platform.get().modVersion(), ClientSettings.switchedOff()));
	}
}
