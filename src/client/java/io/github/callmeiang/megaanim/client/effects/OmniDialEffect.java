package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.client.OmniDial;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Ruleta del Omniaro: chispas en cada clic al girarlo sobre la muñeca.
 *
 * <p>Los clics de cada animación están en {@link OmniDial}; el último elige la mecánica y suelta más chispas.</p>
 */
final class OmniDialEffect {

	private static final int SPARKS = 6;
	private static final int CHOSEN_SPARKS = 14;

	private OmniDialEffect() {
	}


	/** Chispas que saltan del aro. {@code chosen}: el clic que elige la mecánica. */
	static void click(Minecraft client, Vec3 at, boolean chosen, RandomSource random) {
		int count = chosen ? CHOSEN_SPARKS : SPARKS;
		double speed = chosen ? 0.16 : 0.09;
		for (int i = 0; i < count; i++) {
			double angle = Math.PI * 2.0 * (i + random.nextDouble() * 0.5) / count;
			Vec3 velocity = new Vec3(Math.cos(angle) * speed, (random.nextDouble() - 0.3) * speed, Math.sin(angle) * speed);
			MegaShapeParticle spark = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR, at, velocity);
			if (spark != null) {
				spark.colors(MegaColors.WHITE, MegaColors.CYAN, chosen ? MegaColors.GOLD : MegaColors.CYAN)
						.shape(chosen ? 12 : 8, (chosen ? 0.09F : 0.06F) + random.nextFloat() * 0.03F, 0.2F, 0.5F);
			}
		}
	}
}
