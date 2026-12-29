package io.github.callmeiang.megaanim.admin;

import io.github.callmeiang.megaanim.network.ChangeSettingsPayload;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.network.RestrictionsPayload;
import io.github.callmeiang.megaanim.network.SettingsReportPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Qué tiene encendido y apagado cada jugador conectado, para {@code /megaadmin estado}. Lo manda su cliente al entrar y
 * cada vez que cambia algo ({@link SettingsReportPayload}). Al entrar, el servidor le manda a él sus restricciones.
 *
 * <p>Todo se usa desde el hilo del servidor.</p>
 */
public final class PlayerSettings {

	/**
	 * @param version versión del mod en ese cliente
	 * @param off     lo que tiene apagado
	 */
	public record Report(String version, Set<ViewSetting> off) {
	}

	private static final Map<UUID, Report> REPORTS = new HashMap<>();

	private PlayerSettings() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(SettingsReportPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			player.server.execute(() -> {
				if (!player.hasDisconnected()) {
					REPORTS.put(player.getUUID(), new Report(payload.version(), payload.off()));
				}
			});
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendRestrictions(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> REPORTS.remove(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> REPORTS.clear());
	}

	/** @return lo último que mandó, o vacío si no tiene el mod o es una versión sin esta función */
	static Optional<Report> of(ServerPlayer player) {
		return Optional.ofNullable(REPORTS.get(player.getUUID()));
	}

	/** Le cambia esos ajustes. Se anotan ya, sin esperar a que lo confirme, para que {@code estado} no se quede atrás. */
	static void change(ServerPlayer player, Set<ViewSetting> settings, boolean enable) {
		MegaAnimNetworking.send(player, new ChangeSettingsPayload(settings, enable));
		REPORTS.computeIfPresent(player.getUUID(), (id, report) -> {
			Set<ViewSetting> off = new HashSet<>(report.off());
			if (enable) {
				off.removeAll(settings);
			} else {
				off.addAll(settings);
			}
			return new Report(report.version(), off);
		});
	}

	static void sendRestrictions(ServerPlayer player) {
		MegaAnimNetworking.send(player, new RestrictionsPayload(Restrictions.of(player)));
	}
}
