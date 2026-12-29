package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.IntFunction;

/** Colores del Dinamax y piezas que comparten sus efectos y los de los movimientos Z, que las piden con sus colores. */
final class DynamaxParticles {

	static final float[] PINK = {1.0F, 0.22F, 0.62F};
	static final float[] MAGENTA = {0.85F, 0.08F, 0.45F};
	static final float[] RED = {1.0F, 0.16F, 0.2F};
	static final float[] DARK = {0.36F, 0.03F, 0.22F};

	/** Más cerca que esto, el humo del juego se ve como cuadros enormes que tapan la pantalla. */
	private static final double SMOKE_FROM_CAMERA = 9.0;

	private DynamaxParticles() {
	}

	static Vec3 direction(RandomSource random) {
		return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
	}

	static float[] pick(int index) {
		return switch (Math.floorMod(index, 3)) {
			case 0 -> PINK;
			case 1 -> MAGENTA;
			default -> RED;
		};
	}

	/** Partícula de luz que sigue un recorrido. */
	static void shape(Minecraft client, SimpleParticleType type, int ticks, float size, MegaShapeParticle.Path path,
					  float[]... gradient) {
		MegaShapeParticle particle = MegaShapeParticle.spawn(client, type, path.at(0.0F), Vec3.ZERO);
		if (particle != null) {
			particle.colors(gradient).shape(ticks, size, 0.15F, 0.5F).follow(path);
		}
	}

	/** Estallido redondo: cada pieza sale del centro y frena. */
	static void burst(Minecraft client, Vec3 center, int count, double reach, float size, RandomSource random) {
		burst(client, center, count, reach, size, random, DynamaxParticles::pick, MAGENTA);
	}

	/** @param palette color de cada pieza, del blanco a {@code last} */
	static void burst(Minecraft client, Vec3 center, int count, double reach, float size, RandomSource random,
					  IntFunction<float[]> palette, float[] last) {
		for (int i = 0; i < count; i++) {
			Vec3 out = direction(random).scale(reach * (0.5 + random.nextDouble() * 0.6));
			shape(client, i % 3 == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 14 + random.nextInt(8), size,
					life -> center.add(out.scale(slowing(life))), MegaColors.WHITE, palette.apply(i), last);
		}
	}

	/** Aro que se abre en el plano de {@code right} y {@code up}. */
	static void ring(Minecraft client, Vec3 center, Vec3 right, Vec3 up, double radius, int pieces, int ticks, float size) {
		ring(client, center, right, up, radius, pieces, ticks, size, DynamaxParticles::pick, MAGENTA);
	}

	private static void ring(Minecraft client, Vec3 center, Vec3 right, Vec3 up, double radius, int pieces, int ticks, float size,
							 IntFunction<float[]> palette, float[] last) {
		for (int i = 0; i < pieces; i++) {
			double angle = Math.PI * 2.0 * i / pieces;
			Vec3 out = right.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
			shape(client, MegaParticles.MEGA_FLASH, ticks, size, life -> center.add(out.scale(slowing(life))),
					MegaColors.WHITE, palette.apply(i / 4), last);
		}
	}

	/** Aro de cara a la cámara. */
	static void ringToCamera(Minecraft client, Vec3 center, double radius, int pieces, int ticks, float size) {
		ringToCamera(client, center, radius, pieces, ticks, size, DynamaxParticles::pick, MAGENTA);
	}

	static void ringToCamera(Minecraft client, Vec3 center, double radius, int pieces, int ticks, float size,
							 IntFunction<float[]> palette, float[] last) {
		Vec3 view = center.subtract(client.gameRenderer.getMainCamera().getPosition());
		Vec3 side = view.cross(new Vec3(0.0, 1.0, 0.0));
		Vec3 right = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
		ring(client, center, right, right.cross(view).normalize(), radius, pieces, ticks, size, palette, last);
	}

	/** Onda por el suelo que levanta tierra del bloque que haya debajo. */
	static void groundWave(Minecraft client, ClientLevel level, Vec3 feet, double radius, int dust, RandomSource random) {
		groundWave(client, level, feet, radius, dust, random, DynamaxParticles::pick, MAGENTA);
	}

	static void groundWave(Minecraft client, ClientLevel level, Vec3 feet, double radius, int dust, RandomSource random,
						   IntFunction<float[]> palette, float[] last) {
		int pieces = Math.min(72, 20 + (int) (radius * 8.0));
		ring(client, feet.add(0.0, 0.15, 0.0), new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), radius, pieces, 16,
				0.1F + (float) radius * 0.02F, palette, last);
		dust(client, level, feet, radius * 0.55, dust, random);
	}

	/** Trozos del suelo y polvo, en un círculo alrededor de {@code feet}. */
	static void dust(Minecraft client, ClientLevel level, Vec3 feet, double radius, int count, RandomSource random) {
		BlockState ground = level.getBlockState(BlockPos.containing(feet.x, feet.y - 0.2, feet.z));
		boolean smoke = client.gameRenderer.getMainCamera().getPosition().distanceTo(feet) - radius > SMOKE_FROM_CAMERA;
		for (int i = 0; i < count; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double away = radius * (0.6 + random.nextDouble() * 0.5);
			double x = Math.cos(angle);
			double z = Math.sin(angle);
			double speed = 0.12 + random.nextDouble() * 0.2;
			if (smoke && i % 3 == 0) {
				level.addParticle(ParticleTypes.POOF, feet.x + x * away, feet.y + 0.2, feet.z + z * away,
						x * speed, 0.03 + random.nextDouble() * 0.08, z * speed);
			} else if (!ground.isAir()) {
				level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), feet.x + x * away, feet.y + 0.2,
						feet.z + z * away, x * speed * 2.0, 0.25 + random.nextDouble() * 0.35, z * speed * 2.0);
			}
		}
	}

	/** Rápido al principio y frenando: de 0 a 1. */
	static double slowing(float life) {
		double left = 1.0 - Math.min(1.0F, life);
		return 1.0 - left * left * left;
	}
}
