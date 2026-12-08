package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick;
import io.github.callmeiang.megaanim.MegaAnimMod;

/**
 * Avisa en el log si {@code MegaGimmickMixin} no puede engancharse a Mega Showdown.
 *
 * <p>Se comprueba la firma de la que depende el mixin: {@code MegaGimmick.megaEvolve(Pokemon)}.
 * Si existe, el enganche al final del método se aplica sin duda. No se busca el método que Mixin
 * inyecta, porque con {@code require = 0} Mixin lo copia a la clase aunque no encuentre dónde
 * engancharlo, y daría un "aplicado" falso justo cuando MSD haya cambiado.</p>
 *
 * <p>Limitación: si MSD conserva la firma pero cambia lo que hace dentro, esta comprobación no lo ve.
 * Lo cubre la condición {@code isMega} del mixin (no avisa si no hubo mega).</p>
 *
 * <p>Nunca lanza excepciones: una comprobación de diagnóstico no debe tumbar el servidor.</p>
 */
public final class MixinCheck {

	private MixinCheck() {
	}

	public static void verify() {
		try {
			MegaGimmick.class.getDeclaredMethod("megaEvolve", Pokemon.class);
			MegaAnimMod.LOGGER.info("Mega Showdown tiene megaEvolve(Pokemon): la mega fuera de batalla se detecta (solo log).");
		} catch (NoSuchMethodException | LinkageError e) {
			// LinkageError cubre que MSD haya movido o renombrado MegaGimmick o sus tipos.
			MegaAnimMod.LOGGER.warn("El mixin de MegaGimmick NO se aplicó: la mega fuera de batalla no se detectará "
					+ "(¿cambió Mega Showdown?). La mega en batalla sigue funcionando.");
		}
	}
}
