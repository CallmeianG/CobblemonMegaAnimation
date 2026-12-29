package io.github.callmeiang.megaanim.battleend;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Animaciones de victoria y derrota de las batallas entre jugadores. Única clase del apartado que usa la API de Cobblemon.
 *
 * <p>Cobblemon avisa con {@code BATTLE_VICTORY} al resolverse la batalla, también si alguien se rinde. En los empates no
 * hay ganador ni aviso. La animación empieza un poco después, con los Pokémon ya recogidos, y se corta si el jugador se
 * mueve, recibe daño o entra en otra batalla: no debe estorbarle.</p>
 */
public final class BattleEndDetector {

	private static final int START_DELAY_TICKS = 20;
	/** Lo que puede moverse el jugador, en bloques, antes de cortar la animación. */
	private static final double MAX_MOVE = 0.6;

	/** Animación que va a empezar o ya en marcha. */
	private static final class Running {
		private final Outcome outcome;
		private int ticksToStart = START_DELAY_TICKS;
		private int ticksLeft;
		private Vec3 origin;

		private Running(Outcome outcome) {
			this.outcome = outcome;
		}
	}

	private static final Map<UUID, Running> RUNNING = new HashMap<>();

	private BattleEndDetector() {
	}

	public static void register() {
		CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.LOWEST, BattleEndDetector::onVictory);
		ServerTickEvents.END_SERVER_TICK.register(BattleEndDetector::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNNING.clear());
	}

	private static void onVictory(BattleVictoryEvent event) {
		// Entre jugadores: hay alguno en cada bando. Contra salvajes y entrenadores no se celebra.
		if (event.getWinners().stream().noneMatch(PlayerBattleActor.class::isInstance)
				|| event.getLosers().stream().noneMatch(PlayerBattleActor.class::isInstance)) {
			return;
		}
		queue(event.getWinners(), Outcome.VICTORY);
		queue(event.getLosers(), Outcome.DEFEAT);
	}

	private static void queue(List<? extends BattleActor> actors, Outcome outcome) {
		for (BattleActor actor : actors) {
			// La entidad es null si el jugador se desconectó.
			if (actor instanceof PlayerBattleActor playerActor && playerActor.getEntity() != null) {
				ServerPlayer player = playerActor.getEntity();
				player.server.execute(() -> RUNNING.put(player.getUUID(), new Running(outcome)));
			}
		}
	}

	private static void tick(MinecraftServer server) {
		for (Iterator<Map.Entry<UUID, Running>> it = RUNNING.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Running> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null || !tick(player, entry.getValue())) {
				it.remove();
			}
		}
	}

	/** @return si hay que seguir pendiente de este jugador */
	private static boolean tick(ServerPlayer player, Running running) {
		if (running.ticksToStart > 0) {
			return --running.ticksToStart > 0 || canAnimate(player) && start(player, running);
		}
		if (--running.ticksLeft <= 0) {
			MegaAnimNetworking.stop(player); // las personalizadas pueden ser un bucle sin final
			return false;
		}
		if (!canAnimate(player) || player.position().distanceTo(running.origin) > MAX_MOVE) {
			MegaAnimNetworking.stop(player);
			return false;
		}
		return true;
	}

	private static boolean canAnimate(ServerPlayer player) {
		return player.isAlive() && player.hurtTime == 0 && !player.isSpectator() && !player.isPassenger()
				&& !player.isSleeping() && !player.isFallFlying() && !player.isSwimming()
				&& BattleRegistry.getBattleByParticipatingPlayer(player) == null;
	}

	private static boolean start(ServerPlayer player, Running running) {
		Optional<BattleEndChoices.Chosen> chosen = BattleEndChoices.choose(player, running.outcome);
		MegaAnimMod.LOGGER.info("Fin de batalla: jugador={} resultado={} animacion={}", player.getGameProfile().getName(),
				running.outcome.id(), chosen.map(c -> c.animation().toString()).orElse("ninguna"));
		if (chosen.isEmpty()) {
			return false;
		}
		running.origin = player.position();
		running.ticksLeft = chosen.get().durationTicks();
		MegaAnimNetworking.broadcastSimple(player, AnimationGroup.BATTLE_END, chosen.get().animation(),
				chosen.get().durationTicks(), chosen.get().file());
		return true;
	}
}
