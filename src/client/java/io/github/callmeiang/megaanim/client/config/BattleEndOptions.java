package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.battleend.BattleEndChoices;
import io.github.callmeiang.megaanim.client.camera.BattleEndShot;

/**
 * Ajustes del apartado de victorias y derrotas entre jugadores; se suman a los generales.
 *
 * <p>{@code victory} y {@code defeat} guardan el nombre de una animación del mod, {@code random}, {@code none} o
 * {@code custom:<archivo>}; se eligen en {@link BattleEndScreen}.</p>
 */
public class BattleEndOptions {
	public String victory = BattleEndChoices.RANDOM;
	public String defeat = BattleEndChoices.RANDOM;
	public boolean animations = true;
	public boolean customFromOthers = true;
	public boolean cinematicCamera = true;
	public BattleEndShot cameraShot = BattleEndShot.OWN;
	public boolean particles = true;
}
