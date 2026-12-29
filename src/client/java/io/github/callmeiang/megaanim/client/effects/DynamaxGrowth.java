package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * El Pokémon aparece y crece: explosión, tormenta de rayos y energía mientras Mega Showdown lo agranda, y una última
 * onda cuando ya es gigante. Todo se mide con su tamaño de cada momento.
 */
final class DynamaxGrowth {

	/** Lo que tarda Mega Showdown en hacerlo crecer. */
	private static final int GROW_TICKS = 60;
	private static final int LAST_TICK = GROW_TICKS + 12;

	private final EnergyBolts bolts;
	/** Dónde aparece si no hay Pokémon ({@code /megaanim test}): los pies. */
	private final Vec3 fallbackFeet;
	private int age;

	DynamaxGrowth(EnergyBolts bolts, Vec3 fallbackFeet) {
		this.bolts = bolts;
		this.fallbackFeet = fallbackFeet;
	}

	/** @param pokemon puede ser nulo en las pruebas sin combate */
	boolean tick(Minecraft client, ClientLevel level, Entity pokemon, RandomSource random) {
		Vec3 feet = pokemon == null ? fallbackFeet : pokemon.position();
		double height = pokemon == null ? 1.6 : pokemon.getBbHeight();
		double radius = pokemon == null ? 0.6 : pokemon.getBbWidth() * 0.5;
		if (age == 0) {
			explode(client, level, feet, height, radius, random);
		} else if (age <= GROW_TICKS && pokemon != null) {
			storm(client, level, feet, height, radius, random);
		} else if (age == GROW_TICKS + 2 && pokemon != null) {
			roar(client, level, feet, height, radius, random);
		}
		age++;
		return age <= LAST_TICK;
	}

	private void explode(Minecraft client, ClientLevel level, Vec3 feet, double height, double radius, RandomSource random) {
		Vec3 center = feet.add(0.0, height * 0.5, 0.0);
		DynamaxParticles.burst(client, center, 60, radius + 4.5, 0.5F, random);
		DynamaxParticles.ringToCamera(client, center, radius + 5.5, 72, 16, 0.24F);
		DynamaxParticles.groundWave(client, level, feet, radius + 6.5, 60, random);
		// Columna de luz que cae del cielo.
		for (int i = 0; i < 4; i++) {
			Vec3 sky = feet.add((random.nextDouble() - 0.5) * 5.0, 18.0, (random.nextDouble() - 0.5) * 5.0);
			bolts.bolt(() -> sky, () -> center, 0.32F, 9 + i, i % 2 == 0 ? DynamaxParticles.PINK : DynamaxParticles.RED, random);
		}
	}

	private void storm(Minecraft client, ClientLevel level, Vec3 feet, double height, double radius, RandomSource random) {
		// Energía que sube en espiral alrededor del cuerpo.
		for (int i = 0; i < 5; i++) {
			double start = age * 0.3 + Math.PI * 2.0 * i / 5.0;
			// Los modelos son bastante más anchos que su caja: más pegada, la espiral quedaría dentro del cuerpo.
			double reach = radius * 1.7 + 0.8;
			DynamaxParticles.shape(client, i == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 18,
					(i == 0 ? 0.2F : 0.12F) + (float) radius * 0.05F, life -> {
						double angle = start + life * 3.0;
						return feet.add(Math.cos(angle) * reach, 0.1 + life * height, Math.sin(angle) * reach);
					}, MegaColors.WHITE, DynamaxParticles.pick(i), DynamaxParticles.DARK);
		}
		if (age % 3 == 0) {
			strike(feet, height, radius, random);
		}
		if (age % 12 == 0) {
			// Otro rayo del cielo y otra onda, cada vez más grandes.
			Vec3 head = feet.add(0.0, height * 0.9, 0.0);
			Vec3 sky = head.add((random.nextDouble() - 0.5) * 8.0, 16.0, (random.nextDouble() - 0.5) * 8.0);
			bolts.bolt(() -> sky, () -> head, 0.2F + (float) height * 0.02F, 8, DynamaxParticles.RED, random);
			DynamaxParticles.groundWave(client, level, feet, radius * 1.8 + 3.0, 22, random);
		}
	}

	/** Un rayo que recorre el aire junto al cuerpo o cae al suelo a su lado. */
	private void strike(Vec3 feet, double height, double radius, RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2.0;
		double turn = angle + 0.7 + random.nextDouble() * 0.8;
		double near = radius * 1.3 + 0.5;
		double far = radius * 1.7 + 1.2 + random.nextDouble() * 1.5;
		Vec3 top = feet.add(Math.cos(angle) * near, height * (0.6 + random.nextDouble() * 0.6), Math.sin(angle) * near);
		Vec3 end = feet.add(Math.cos(turn) * far, random.nextBoolean() ? 0.1 : height * random.nextDouble() * 0.6,
				Math.sin(turn) * far);
		float width = 0.08F + (float) height * 0.02F;
		bolts.bolt(() -> top, () -> end, width, 6 + random.nextInt(3), DynamaxParticles.pick(random.nextInt(3)), random);
	}

	/** Ya es gigante: la onda más grande y rayos en todas direcciones. */
	private void roar(Minecraft client, ClientLevel level, Vec3 feet, double height, double radius, RandomSource random) {
		Vec3 center = feet.add(0.0, height * 0.55, 0.0);
		DynamaxParticles.groundWave(client, level, feet, radius * 2.0 + 7.0, 90, random);
		DynamaxParticles.ringToCamera(client, center, height * 1.3, 90, 18, 0.32F);
		for (int i = 0; i < 8; i++) {
			strike(feet, height, radius, random);
		}
	}
}
