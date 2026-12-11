package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Final de la mega, cuando el Pokémon ya cambió de forma: la onda expansiva ({@link ShockwaveEffect}) sale de la
 * esfera mientras las dos espirales ({@link SpiralEffect}) suben alrededor del jugador y, cuando se juntan arriba,
 * desde ese punto se forma el emblema ({@link EmblemEffect}).
 */
final class FinaleEffect {

	private final ShockwaveEffect shockwave;
	private final SpiralEffect spiral;
	private final Vec3 top;
	private final RandomSource random;
	private EmblemEffect emblem;
	private boolean shockwaveRunning = true;
	private boolean spiralRunning = true;
	private int age;

	/**
	 * @param feet    pies del jugador
	 * @param top     centro del emblema
	 * @param orb     dónde estaba la esfera
	 * @param bodyYaw hacia dónde mira el cuerpo del jugador, en grados
	 */
	FinaleEffect(Minecraft client, Vec3 feet, Vec3 top, Vec3 orb, float bodyYaw, RandomSource random) {
		this.shockwave = new ShockwaveEffect(client, orb, bodyYaw);
		this.spiral = new SpiralEffect(feet, top);
		this.top = top;
		this.random = random;
	}

	/** @return si sigue en marcha */
	boolean tick(Minecraft client) {
		age++;
		if (shockwaveRunning) {
			shockwaveRunning = shockwave.tick();
		}
		if (spiralRunning) {
			spiralRunning = spiral.tick(client);
		}
		if (emblem == null && age >= SpiralEffect.RISE_TICKS) {
			emblem = new EmblemEffect(client, top, top, random);
		}
		boolean emblemRunning = emblem != null && emblem.tick(client);
		return shockwaveRunning || spiralRunning || emblemRunning || emblem == null;
	}
}
