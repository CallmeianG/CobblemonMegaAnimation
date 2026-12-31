package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Estallido de la esfera, en pixel art:
 *
 * <ol>
 *   <li>un destello blanco corto;</li>
 *   <li>estelas de estrellas que salen disparadas en todas direcciones, de violeta a rosa y dorado;</li>
 *   <li>un anillo dorado que se abre por el suelo;</li>
 *   <li>una cúpula de burbujas que rodea al jugador y se junta arriba, donde aparece el símbolo, que sale entre un
 *       anillo de estrellas.</li>
 * </ol>
 */
final class BurstEffect {

	private static final int FLASHES = 14;
	private static final int STREAMS = 11;
	private static final int STREAM_TICKS = 7;
	/** Cuánto avanza cada estela por tick, en bloques. */
	private static final double STREAM_STEP = 0.42;
	private static final int GROUND_STARS = 30;
	private static final int DOME_BUBBLES = 32;
	private static final double DOME_RADIUS = 1.5;
	private static final int HALO_STARS = 12;

	private final Vec3 feet;
	private final Vec3 top;
	private final Vec3 orb;
	private final boolean flash;
	private final RandomSource random;
	private final List<Vec3> streams = new ArrayList<>();
	private int age;

	BurstEffect(Vec3 feet, Vec3 top, Vec3 orb, boolean flash, RandomSource random) {
		this.feet = feet;
		this.top = top;
		this.orb = orb;
		this.flash = flash;
		this.random = random;
		for (int i = 0; i < STREAMS; i++) {
			// Repartidas alrededor; casi todas hacia los lados y hacia arriba, para no perderse en el suelo.
			double yaw = Math.PI * 2.0 * (i + random.nextDouble() * 0.6) / STREAMS;
			double pitch = -0.15 + random.nextDouble() * 1.05;
			streams.add(new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch)));
		}
	}

	/** @return si sigue en marcha */
	boolean tick(Minecraft client) {
		age++;
		if (age == 1) {
			if (flash) {
				flash(client);
			}
			groundRing(client);
			dome(client);
		}
		if (age <= STREAM_TICKS) {
			for (Vec3 direction : streams) {
				streamStars(client, direction);
			}
		}
		if (age == SpiralEffect.RISE_TICKS) {
			halo(client);
		}
		return age < SpiralEffect.RISE_TICKS;
	}

	private void flash(Minecraft client) {
		for (int i = 0; i < FLASHES; i++) {
			Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
			MegaShapeParticle puff = MegaShapeParticle.spawn(client, MegaParticles.MEGA_FLASH, orb.add(out.scale(0.15)),
					out.scale(0.11));
			if (puff != null) {
				puff.colors(MegaColors.WHITE, MegaColors.WHITE, MegaColors.PINK)
						.shape(6 + random.nextInt(4), 0.28F + random.nextFloat() * 0.16F, 0.3F, 0.45F);
			}
		}
	}

	/** Dos estrellas más en la punta de la estela: se quedan casi quietas y dibujan el rastro. */
	private void streamStars(Minecraft client, Vec3 direction) {
		for (int i = 0; i < 2; i++) {
			double reach = 0.2 + (age - 1 + i * 0.5) * STREAM_STEP;
			Vec3 jitter = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);
			MegaShapeParticle star = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR,
					orb.add(direction.scale(reach)).add(jitter.scale(0.12)), direction.scale(0.05));
			if (star != null) {
				star.colors(MegaColors.PURPLE, MegaColors.MAGENTA, MegaColors.PINK, MegaColors.GOLD)
						.shape(14 + random.nextInt(12), 0.12F + random.nextFloat() * 0.13F, 0.1F, 0.35F);
			}
		}
	}

	private void groundRing(Minecraft client) {
		for (int i = 0; i < GROUND_STARS; i++) {
			double angle = Math.PI * 2.0 * i / GROUND_STARS;
			Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			MegaShapeParticle star = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR,
					feet.add(out.scale(0.5)).add(0.0, 0.12, 0.0), out.scale(0.3));
			if (star != null) {
				star.colors(MegaColors.WHITE, MegaColors.GOLD, MegaColors.GOLD).shape(22, 0.11F, 0.1F, 0.45F);
			}
		}
	}

	/** Las burbujas se abren desde la esfera hasta rodear al jugador y luego se juntan donde sale el símbolo. */
	private void dome(Minecraft client) {
		Vec3 center = feet.add(0.0, 1.0, 0.0);
		for (int i = 0; i < DOME_BUBBLES; i++) {
			double y = 1.0 - 1.3 * (i + 0.5) / DOME_BUBBLES; // de arriba a un poco por debajo del centro
			double ring = Math.sqrt(1.0 - y * y);
			double angle = Math.PI * (3.0 - Math.sqrt(5.0)) * i;
			MegaShapeParticle.Path path = life -> {
				double open = 1.0 - Math.pow(1.0 - Math.min(1.0, life / 0.35), 3.0);
				double close = Math.max(0.0, (life - 0.4) / 0.6);
				close = close * close * (3.0 - 2.0 * close);
				double turned = angle + life * 1.6;
				Vec3 onDome = center.add(Math.cos(turned) * ring * DOME_RADIUS, y * DOME_RADIUS,
						Math.sin(turned) * ring * DOME_RADIUS);
				return orb.lerp(onDome, open).lerp(top, close);
			};
			MegaShapeParticle bubble = MegaShapeParticle.spawn(client, MegaParticles.MEGA_BUBBLE, orb, Vec3.ZERO);
			if (bubble != null) {
				bubble.follow(path).colors(i % 3 == 0 ? MegaColors.WHITE : MegaColors.PURPLE, MegaColors.MAGENTA, MegaColors.PINK)
						.shape(SpiralEffect.RISE_TICKS + random.nextInt(3), 0.10F + random.nextFloat() * 0.07F, 0.2F, 0.8F);
			}
		}
	}

	/** Estrellas que se abren en círculo alrededor del símbolo cuando aparece: lo enmarcan sin taparlo. */
	private void halo(Minecraft client) {
		for (int i = 0; i < HALO_STARS; i++) {
			double angle = Math.PI * 2.0 * i / HALO_STARS;
			Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			MegaShapeParticle star = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR, top.add(out.scale(0.8)),
					out.scale(0.09));
			if (star != null) {
				star.colors(MegaColors.WHITE, i % 2 == 0 ? MegaColors.CYAN : MegaColors.MAGENTA)
						.shape(18, 0.11F, 0.15F, 0.4F);
			}
		}
	}
}
