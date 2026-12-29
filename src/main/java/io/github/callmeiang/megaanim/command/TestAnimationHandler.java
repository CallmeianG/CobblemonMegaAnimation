package io.github.callmeiang.megaanim.command;

import io.github.callmeiang.megaanim.admin.Restrictions;
import io.github.callmeiang.megaanim.battleend.BattleEndAnimations;
import io.github.callmeiang.megaanim.detect.ActivatorLookup;
import io.github.callmeiang.megaanim.detect.ZCrystalTypes;
import io.github.callmeiang.megaanim.network.DynamaxEffectsPayload;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.network.TeraEffectsPayload;
import io.github.callmeiang.megaanim.network.TestAnimationRequestPayload;
import io.github.callmeiang.megaanim.network.ZMoveEffectsPayload;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.ActivatorAnimations;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import io.github.callmeiang.megaanim.selector.JokeDice;
import io.github.callmeiang.megaanim.selector.Mechanic;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Lado servidor de {@code /megaanim test [animación]}: recibe {@link TestAnimationRequestPayload} y lanza la
 * animación sobre quien la pide, si es operador.
 *
 * <p>Por qué un paquete y no un comando del servidor: si el servidor registra también {@code /megaanim}, Fabric
 * junta las dos raíces al mandar el árbol de comandos y los subcomandos del cliente se pierden del autocompletado
 * (ver {@code ClientCommandInternals.copyChildren} y la sección 5 de {@code docs/research.md}). Así {@code /megaanim}
 * existe solo en el cliente, que manda este paquete para {@code test}.</p>
 *
 * <p>Los textos van como claves de traducción: cada cliente los ve en su idioma.</p>
 */
public final class TestAnimationHandler {

	private TestAnimationHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(TestAnimationRequestPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			// Al hilo del servidor, por si el receptor se ejecuta en el de red.
			player.server.execute(() -> handle(player, payload.animation()));
		});
	}

	private static void handle(ServerPlayer player, Optional<ResourceLocation> requested) {
		if (player.hasDisconnected()) {
			return;
		}
		// El cliente solo oculta la opción: quien decide es el servidor.
		if (!player.hasPermissions(Commands.LEVEL_GAMEMASTERS)) {
			player.sendSystemMessage(Component.translatable("megaanim.command.test.no_permission"));
			return;
		}
		AnimationGroup group = requested.map(AnimationGroup::of)
				.orElseGet(() -> AnimationGroup.of(AnimationSelector.select(ActivatorLookup.findMegaActivator(player))));
		if (Restrictions.blocksAnimations(player, group)) {
			player.sendSystemMessage(Component.translatable("megaanim.admin.menu.restricted.tooltip"));
			return;
		}
		// Sin pausa en el momento clave: aquí no hay Pokémon que se transforme y al que esperar.
		if (requested.isEmpty()) {
			ActivatorAnimation equipped = AnimationSelector.select(ActivatorLookup.findMegaActivator(player));
			ActivatorAnimation chosen = JokeDice.roll(player, equipped);
			MegaAnimNetworking.broadcast(player, AnimationGroup.of(equipped), chosen.animation(), chosen.durationTicks(), keyTick(chosen),
					PlayAnimationPayload.NO_TICK, false, 0, chosen.activatorPosition());
			player.sendSystemMessage(Component.translatable("megaanim.command.test.sent_selected",
					chosen.animation().toString(), chosen.id().toString()));
			return;
		}
		ResourceLocation animation = requested.get();
		Optional<ActivatorAnimation> entry = ActivatorAnimations.findByAnimation(animation);
		int duration = entry.map(ActivatorAnimation::durationTicks)
				.or(() -> BattleEndAnimations.byAnimation(animation).map(BattleEndAnimations.Entry::durationTicks)).orElse(MegaAnimNetworking.FALLBACK_DURATION_TICKS);
		int keyTick = entry.map(TestAnimationHandler::keyTick).orElse(PlayAnimationPayload.NO_TICK);
		MegaAnimNetworking.broadcast(player, AnimationGroup.of(animation), animation, duration, keyTick,
				PlayAnimationPayload.NO_TICK, false, 0,
				entry.flatMap(ActivatorAnimation::activatorPosition));
		if (entry.filter(e -> e.mechanic() == Mechanic.TERA).isPresent()) {
			MegaAnimNetworking.broadcastTeraEffects(player, "stellar", TeraEffectsPayload.NO_POKEMON);
		}
		if (entry.filter(e -> e.mechanic() == Mechanic.DYNAMAX).isPresent()) {
			MegaAnimNetworking.broadcastDynamaxEffects(player,
					ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball"), DynamaxEffectsPayload.NO_POKEMON);
		}
		if (entry.filter(e -> e.mechanic() == Mechanic.Z_MOVE).isPresent()) {
			MegaAnimNetworking.broadcastZMoveEffects(player, ZCrystalTypes.ofAnimation(animation), ZMoveEffectsPayload.NO_POKEMON);
		}
		player.sendSystemMessage(Component.translatable("megaanim.command.test.sent", animation.toString()));
	}

	private static int keyTick(ActivatorAnimation entry) {
		if (entry.mechanic() != Mechanic.MEGA) {
			return PlayAnimationPayload.NO_TICK; // los efectos del momento clave son solo de la mega
		}
		return entry.transformAtTick().orElse(PlayAnimationPayload.NO_TICK);
	}
}
