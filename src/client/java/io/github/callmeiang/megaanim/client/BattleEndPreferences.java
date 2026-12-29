package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.battleend.BattleEndChoices;
import io.github.callmeiang.megaanim.battleend.Outcome;
import io.github.callmeiang.megaanim.network.BattleEndChoicePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * Le dice al servidor qué animación de victoria y de derrota quiere este jugador: al entrar y cada vez que la cambia. La
 * elige el servidor, y no cada cliente, para que todos vean la misma.
 */
public final class BattleEndPreferences {

	/** Delante del nombre del archivo, en los ajustes. */
	public static final String CUSTOM_PREFIX = BattleEndChoices.CUSTOM + ":";

	private BattleEndPreferences() {
	}

	public static void register() {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
			for (Outcome outcome : Outcome.values()) {
				send(outcome);
			}
		}));
		ClientSettings.onBattleEndChoice(BattleEndPreferences::send);
	}

	/** Manda lo elegido para ese resultado. */
	public static void send(Outcome outcome) {
		// Sin mundo, o en un servidor sin el mod, no hay a quién decírselo.
		if (Minecraft.getInstance().getConnection() == null || !ClientPlayNetworking.canSend(BattleEndChoicePayload.TYPE)) {
			return;
		}
		String choice = ClientSettings.battleEndChoice(outcome);
		if (!choice.startsWith(CUSTOM_PREFIX)) {
			ClientPlayNetworking.send(new BattleEndChoicePayload(outcome.id(), choice, new byte[0], 0));
			return;
		}
		CustomAnimations.Loaded loaded = CustomAnimations.load(choice.substring(CUSTOM_PREFIX.length()));
		if (loaded.problem().isPresent()) {
			MegaAnimMod.LOGGER.warn("La animación {} no se puede usar ({}); se usará una al azar.", choice, loaded.problem().get());
			ClientPlayNetworking.send(new BattleEndChoicePayload(outcome.id(), BattleEndChoices.RANDOM, new byte[0], 0));
			return;
		}
		ClientPlayNetworking.send(new BattleEndChoicePayload(outcome.id(), BattleEndChoices.CUSTOM, loaded.packed(), loaded.durationTicks()));
	}
}
