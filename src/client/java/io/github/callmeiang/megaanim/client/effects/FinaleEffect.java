package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Final de la mega, cuando el Pokémon ya cambió de forma: la esfera estalla ({@link BurstEffect}) mientras las dos espirales ({@link SpiralEffect}) suben alrededor del jugador y, cuando se juntan arriba,
 * desde ese punto aparece el símbolo de Mega Showdown ({@link MsdMegaSymbol}). Si no se puede lanzar, se forma el
 * emblema propio ({@link EmblemEffect}).
 */
final class FinaleEffect {

	/** Las espirales acaban esta distancia por debajo del centro del símbolo, para no cruzarse con él. */
	private static final double SPIRAL_GAP = 0.95;

	private final BurstEffect burst;
	private final SpiralEffect spiral;
	private final Vec3 top;
	private final RandomSource random;
	private final SixSevenEffects.SixSevenSymbol joke;
	/** Si ya se lanzó el símbolo (de MSD o el propio). */
	private boolean symbolShown;
	/** Emblema propio, solo si el de MSD no se pudo lanzar. */
	private EmblemEffect emblem;
	private boolean burstRunning = true;
	private boolean spiralRunning = true;
	private int age;

	/**
	 * @param feet  pies del jugador
	 * @param top   centro del símbolo
	 * @param orb   dónde estaba la esfera
	 * @param flash si se ve el destello blanco (no en primera persona: taparía la pantalla)
	 * @param joke  números de la broma del 67, que sustituyen al símbolo, o {@code null} en una mega normal
	 */
	FinaleEffect(Vec3 feet, Vec3 top, Vec3 orb, boolean flash, SixSevenEffects.SixSevenSymbol joke, RandomSource random) {
		this.joke = joke;
		this.burst = new BurstEffect(feet, top, orb, flash, random);
		this.spiral = new SpiralEffect(feet, top.subtract(0.0, SPIRAL_GAP, 0.0));
		this.top = top;
		this.random = random;
	}

	/** @return si sigue en marcha */
	boolean tick(Minecraft client) {
		age++;
		if (burstRunning) {
			burstRunning = burst.tick(client);
		}
		if (spiralRunning) {
			spiralRunning = spiral.tick(client);
		}
		if (joke != null) {
			return joke.tick(client, top, random) || burstRunning || spiralRunning;
		}
		if (!symbolShown && age >= SpiralEffect.RISE_TICKS) {
			symbolShown = true;
			// El símbolo de MSD lo dibuja Cobblemon por su cuenta: no hay que seguirlo tick a tick.
			if (client.level == null || !MsdMegaSymbol.spawn(client.level, top)) {
				emblem = new EmblemEffect(client, top, top, random);
			}
		}
		boolean emblemRunning = emblem != null && emblem.tick(client);
		return burstRunning || spiralRunning || emblemRunning || !symbolShown;
	}
}
