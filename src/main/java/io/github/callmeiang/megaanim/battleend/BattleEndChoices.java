package io.github.callmeiang.megaanim.battleend;

import io.github.callmeiang.megaanim.network.BattleEndChoicePayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Qué animación de victoria y de derrota quiere cada jugador conectado. La elige en su menú y su cliente la manda al
 * entrar y cada vez que la cambia ({@link BattleEndChoicePayload}). Quien no manda nada usa {@link #RANDOM}.
 *
 * <p>Todo se usa desde el hilo del servidor.</p>
 */
public final class BattleEndChoices {

	/** Una del mod al azar, sin repetir la última. */
	public static final String RANDOM = "random";
	/** Ninguna: el jugador no se anima. */
	public static final String NONE = "none";
	/** El archivo que mandó el jugador. */
	public static final String CUSTOM = "custom";

	/** Si se admiten las animaciones personalizadas; apagada, quien tenga una elegida usa una al azar. */
	private static final GameRules.Key<GameRules.BooleanValue> CUSTOM_RULE = GameRuleRegistry.register(
			"megaanimCustomAnimations", GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(true));

	/** Lo elegido por un jugador para un resultado. {@code file} solo importa con {@link #CUSTOM}. */
	private record Choice(String name, byte[] file, int durationTicks) {
		private static final Choice DEFAULT = new Choice(RANDOM, new byte[0], 0);
	}

	/**
	 * Animación que toca.
	 *
	 * @param file archivo de la personalizada, o vacío si es del mod
	 */
	public record Chosen(ResourceLocation animation, int durationTicks, Optional<byte[]> file) {
	}

	private static final Map<UUID, Map<Outcome, Choice>> CHOICES = new HashMap<>();
	private static final Map<UUID, Map<Outcome, String>> LAST_RANDOM = new HashMap<>();

	private BattleEndChoices() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(BattleEndChoicePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			player.server.execute(() -> receive(player, payload));
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			CHOICES.remove(handler.player.getUUID());
			LAST_RANDOM.remove(handler.player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			CHOICES.clear();
			LAST_RANDOM.clear();
		});
	}

	private static void receive(ServerPlayer player, BattleEndChoicePayload payload) {
		Optional<Outcome> outcome = Outcome.byId(payload.outcome());
		if (player.hasDisconnected() || outcome.isEmpty()) {
			return;
		}
		String name = payload.choice();
		Choice choice = Choice.DEFAULT;
		if (name.equals(NONE) || BattleEndAnimations.byName(outcome.get(), name).isPresent()) {
			choice = new Choice(name, new byte[0], 0);
		} else if (name.equals(CUSTOM) && CustomAnimationFile.unpack(payload.file()).isPresent()) {
			choice = new Choice(name, payload.file(),
					Math.clamp(payload.durationTicks(), CustomAnimationFile.MIN_TICKS, CustomAnimationFile.MAX_TICKS));
		}
		CHOICES.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Outcome.class)).put(outcome.get(), choice);
	}

	/** @return la animación que toca ahora, o vacío si el jugador no quiere ninguna */
	static Optional<Chosen> choose(ServerPlayer player, Outcome outcome) {
		Choice choice = CHOICES.getOrDefault(player.getUUID(), Map.of()).getOrDefault(outcome, Choice.DEFAULT);
		if (choice.name().equals(NONE)) {
			return Optional.empty();
		}
		if (choice.name().equals(CUSTOM) && player.serverLevel().getGameRules().getBoolean(CUSTOM_RULE)) {
			return Optional.of(new Chosen(CustomAnimationFile.id(player.getUUID(), outcome), choice.durationTicks(),
					Optional.of(choice.file())));
		}
		BattleEndAnimations.Entry entry = BattleEndAnimations.byName(outcome, choice.name())
				.orElseGet(() -> random(player, outcome));
		return Optional.of(new Chosen(entry.animation(), entry.durationTicks(), Optional.empty()));
	}

	private static BattleEndAnimations.Entry random(ServerPlayer player, Outcome outcome) {
		Map<Outcome, String> last = LAST_RANDOM.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Outcome.class));
		List<BattleEndAnimations.Entry> options = BattleEndAnimations.of(outcome).stream()
				.filter(entry -> !entry.name().equals(last.get(outcome))).toList();
		BattleEndAnimations.Entry entry = options.get(player.getRandom().nextInt(options.size()));
		last.put(outcome, entry.name());
		return entry;
	}
}
