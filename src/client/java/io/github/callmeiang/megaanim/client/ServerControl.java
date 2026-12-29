package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewOption;
import io.github.callmeiang.megaanim.admin.ViewSetting;
import io.github.callmeiang.megaanim.network.ChangeSettingsPayload;
import io.github.callmeiang.megaanim.network.RestrictionsPayload;
import io.github.callmeiang.megaanim.network.SettingsReportPayload;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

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
		ClientPlayNetworking.registerGlobalReceiver(RestrictionsPayload.TYPE, (payload, context) -> {
			restrictions = Set.copyOf(payload.blocked());
			ClientSettings.refreshScreen();
			restrictionsChanged.run();
		});
		ClientPlayNetworking.registerGlobalReceiver(ChangeSettingsPayload.TYPE, (payload, context) -> {
			payload.settings().forEach(setting -> ClientSettings.set(setting, payload.enabled()));
			ClientSettings.refreshScreen();
			reportPending = true; // aunque no haya cambiado nada
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> reportPending = true));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> restrictions = Set.of()));
		ClientSettings.onChanged(() -> reportPending = true);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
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
		if (!ClientPlayNetworking.canSend(SettingsReportPayload.TYPE)) {
			return; // el servidor no tiene el mod, o es una versión anterior
		}
		String version = FabricLoader.getInstance().getModContainer(MegaAnimMod.MOD_ID)
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
		ClientPlayNetworking.send(new SettingsReportPayload(version, ClientSettings.switchedOff()));
	}
}
