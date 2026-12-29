package io.github.callmeiang.megaanim.battleend;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/**
 * Animaciones de victoria y derrota del mod. Van en código, y no en datos como las de los activadores, porque el menú
 * del cliente tiene que ofrecerlas aunque no esté en ningún mundo.
 *
 * <p>Para añadir una: su archivo {@code player_animations/<victory|defeat>_<nombre>.animation.json}, una línea aquí, sus
 * dos textos ({@code megaanim.battle_end.<victory|defeat>.<nombre>}, con {@code .desc}) y, si quieres, sus efectos
 * ({@code BattleEndEffects}) y su cámara ({@code CameraPath}); sin ellos usa los generales.</p>
 */
public final class BattleEndAnimations {

	/**
	 * @param name          nombre corto: el que se guarda en los ajustes
	 * @param durationTicks lo que dura su archivo
	 */
	public record Entry(Outcome outcome, String name, int durationTicks) {

		public ResourceLocation animation() {
			return ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, outcome.id() + "_" + name);
		}
	}

	private static final List<Entry> ALL = List.of(
			new Entry(Outcome.VICTORY, "drill", 120),
			new Entry(Outcome.VICTORY, "champion", 104),
			new Entry(Outcome.VICTORY, "bow", 104),
			new Entry(Outcome.VICTORY, "jump", 98),
			new Entry(Outcome.VICTORY, "flex", 108),
			new Entry(Outcome.VICTORY, "explosion", 110),
			new Entry(Outcome.VICTORY, "powerup", 109),
			new Entry(Outcome.VICTORY, "dance", 132),
			new Entry(Outcome.VICTORY, "clap", 100),
			new Entry(Outcome.VICTORY, "dab", 99),
			new Entry(Outcome.VICTORY, "pose", 108),
			new Entry(Outcome.VICTORY, "threat", 114),
			new Entry(Outcome.DEFEAT, "knees", 120),
			new Entry(Outcome.DEFEAT, "faint", 128),
			new Entry(Outcome.DEFEAT, "cry", 114),
			new Entry(Outcome.DEFEAT, "facepalm", 106),
			new Entry(Outcome.DEFEAT, "tantrum", 106),
			new Entry(Outcome.DEFEAT, "corner", 132),
			new Entry(Outcome.DEFEAT, "respect", 106),
			new Entry(Outcome.DEFEAT, "revenge", 122),
			new Entry(Outcome.DEFEAT, "ash", 124),
			new Entry(Outcome.DEFEAT, "shrug", 106),
			new Entry(Outcome.DEFEAT, "scream", 120),
			new Entry(Outcome.DEFEAT, "blastoff", 120));

	private BattleEndAnimations() {
	}

	public static List<Entry> of(Outcome outcome) {
		return ALL.stream().filter(entry -> entry.outcome() == outcome).toList();
	}

	public static Optional<Entry> byName(Outcome outcome, String name) {
		return ALL.stream().filter(entry -> entry.outcome() == outcome && entry.name().equals(name)).findFirst();
	}

	public static Optional<Entry> byAnimation(ResourceLocation animation) {
		return ALL.stream().filter(entry -> entry.animation().equals(animation)).findFirst();
	}
}
