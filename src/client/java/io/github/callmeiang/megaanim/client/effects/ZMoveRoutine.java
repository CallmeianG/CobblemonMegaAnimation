package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/**
 * Guion de los efectos en cada animación de los movimientos Z. Hay un baile por tipo ({@code z_<tipo>}) y uno por cada
 * cristal con baile o gesto propio ({@code z_<cristal>}); con el Omniaro, los mismos con {@code omni_ring_} delante. Todos
 * comparten los tiempos, salvo los de Pikachu.
 *
 * @param wrist   muñeca del activador
 * @param flash   las muñecas se cruzan delante de la cara y el activador brilla
 * @param aura    empieza a crecer el aura alrededor del jugador
 * @param full    pose final: el aura está completa
 * @param release el aura sale hacia el Pokémon en cintas
 * @param hit     llegan; debe coincidir con {@code transform_at_tick} de sus datos
 * @param gesture si después del impacto el jugador hace el gesto propio del cristal
 * @param digits  broma del 67: tick en que salen los números, o {@link #NO_DIGITS}
 */
public record ZMoveRoutine(ResourceLocation animation, ActivatorAnchor wrist, int flash, int aura, int full, int release, int hit,
						   boolean gesture, int digits) {

	private static final int NO_DIGITS = -1;
	private static final String OMNI_PREFIX = "omni_ring_";
	/** Lo que tarda el Omniaro en girar la ruleta antes de empezar el mismo baile. */
	private static final int OMNI_DELAY = 17;
	/** Cristales cuyo Pokémon tiene un gesto propio del entrenador durante el ataque. */
	private static final Set<String> GESTURES = Set.of("aloraichium", "snorlium", "incinium", "primarium", "lycanium", "mimikium",
			"tapunium");

	/** @return el guion de esa animación, o {@code null} si no es de un movimiento Z del mod */
	public static ZMoveRoutine of(ResourceLocation animation) {
		if (animation == null || !animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			return null;
		}
		String path = animation.getPath();
		if (path.equals("six_seven_z_move")) {
			// Broma del 67: en vez del aura, los números. Vale para el Aro Z y el Omniaro.
			return new ZMoveRoutine(animation, ActivatorAnchor.LEFT_WRIST, 4, 10, 48, 60, 72, false, 10);
		}
		boolean omni = path.startsWith(OMNI_PREFIX);
		String name = omni ? path.substring(OMNI_PREFIX.length()) : path;
		if (!name.startsWith("z_")) {
			return null;
		}
		name = name.substring(2);
		int start = omni ? OMNI_DELAY : 0;
		ActivatorAnchor wrist = omni ? ActivatorAnchor.RIGHT_WRIST : ActivatorAnchor.LEFT_WRIST;
		return switch (name) {
			case "pikanium" -> new ZMoveRoutine(animation, wrist, start + 6, start + 46, start + 91, start + 107, start + 119, false, NO_DIGITS);
			case "pikashunium" -> new ZMoveRoutine(animation, wrist, start + 6, start + 35, start + 55, start + 71, start + 83, false, NO_DIGITS);
			default -> new ZMoveRoutine(animation, wrist, start + 6, start + 35, start + 68, start + 84, start + 96,
					GESTURES.contains(name), NO_DIGITS);
		};
	}

	/** Si es la broma del 67. */
	boolean joke() {
		return digits != NO_DIGITS;
	}
}
