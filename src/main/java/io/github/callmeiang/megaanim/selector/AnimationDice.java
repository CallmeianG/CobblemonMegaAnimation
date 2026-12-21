package io.github.callmeiang.megaanim.selector;

import com.mojang.serialization.Codec;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Map;

/**
 * Dado para los activadores con varias animaciones ({@code variants}): cada tirada saca un número al azar, pero nunca
 * el de la anterior.
 *
 * <p>El último número se guarda en el propio jugador, así que se conserva al salir del mundo, al reiniciar el servidor
 * y al morir. Va por entrada de {@code activator_animations}: todas las pulseras normales comparten dado.</p>
 */
public final class AnimationDice {

	/** Entrada → último número que salió (desde 1). */
	private static final AttachmentType<Map<ResourceLocation, Integer>> LAST_ROLLS = AttachmentRegistry.create(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "last_rolls"),
			builder -> builder.persistent(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT)).copyOnDeath());

	private AnimationDice() {
	}

	/** Carga la clase al iniciar el mod: el dato tiene que estar registrado antes de leer a ningún jugador. */
	public static void register() {
	}

	/**
	 * Tira el dado y recuerda el número. Llamar solo cuando la animación se va a reproducir: cada llamada gasta una
	 * tirada.
	 *
	 * @return la animación que ha tocado, o la propia entrada si no tiene variantes
	 */
	public static ActivatorAnimation roll(ServerPlayer player, ActivatorAnimation entry) {
		int sides = entry.variants().size() + 1;
		if (sides == 1) {
			return entry;
		}
		Map<ResourceLocation, Integer> rolls = new HashMap<>(player.getAttachedOrElse(LAST_ROLLS, Map.of()));
		int last = rolls.getOrDefault(entry.id(), 0);
		int number = next(last, sides, player.getRandom());
		rolls.put(entry.id(), number);
		player.setAttached(LAST_ROLLS, Map.copyOf(rolls));

		ActivatorAnimation chosen = number == 1 ? entry : entry.variants().get(number - 2);
		MegaAnimMod.LOGGER.info("Dado de {} para {}: sale {} de {} (anterior: {}) -> {}", entry.id(),
				player.getGameProfile().getName(), number, sides, last == 0 ? "ninguno" : last, chosen.animation());
		return chosen;
	}

	/** Número de 1 a {@code sides} distinto de {@code last}, todos con la misma probabilidad. */
	private static int next(int last, int sides, RandomSource random) {
		if (last < 1 || last > sides) {
			return 1 + random.nextInt(sides); // primera vez, o un paquete de datos quitó variantes
		}
		// Se tira un dado con una cara menos y se salta la que ya salió.
		int number = 1 + random.nextInt(sides - 1);
		return number >= last ? number + 1 : number;
	}
}
