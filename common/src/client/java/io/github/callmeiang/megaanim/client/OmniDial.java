package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.effects.DynamaxRoutine;
import io.github.callmeiang.megaanim.client.effects.ZMoveRoutine;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Ruleta del Omniaro: en qué ticks de cada animación hace clic y cuánto ha girado el aro.
 *
 * <p>Cada animación del Omniaro (una por mecánica) tiene sus clics. En cada uno el aro da un cuarto de vuelta alrededor
 * de la muñeca ({@link OmniRingSpin}) y saltan chispas; el último elige la mecánica. Para una mecánica nueva, añade su
 * animación al {@code switch} de {@link #clicks}: con otro número de clics se para en otro símbolo.</p>
 */
public final class OmniDial {

	private static final int[] NONE = {};
	private static final int[] Z_MOVE = {8, 14};
	/** Lo que tarda cada cuarto de vuelta; acaba justo en el clic. */
	private static final float TURN_TICKS = 4.0F;
	private static final float STEP_DEGREES = 90.0F;

	private OmniDial() {
	}

	/** Ticks de la animación en que la ruleta hace clic, en orden; vacío si no es del Omniaro. */
	public static int[] clicks(ResourceLocation animation) {
		if (!animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			return NONE;
		}
		return switch (animation.getPath()) {
			case "omni_ring_mega" -> new int[]{11, 18, 25, 29};
			case "omni_ring_tera" -> new int[]{10, 16, 22};
			case "omni_ring_dynamax" -> new int[]{9, 13, 17, 21, 25};
			// Movimientos Z: hay un baile por tipo y todos empiezan igual.
			default -> animation.getPath().startsWith("omni_ring_z_") ? Z_MOVE : NONE;
		};
	}

	/** Cuánto ha girado ahora el aro del jugador, en grados; 0 si no está con una animación del Omniaro. */
	static float angle(AbstractClientPlayer player, float partialTicks) {
		ResourceLocation animation = AnimationPlayer.currentAnimation(player);
		if (animation == null) {
			return 0.0F;
		}
		int[] clicks = clicks(animation);
		float time = AnimationPlayer.currentTime(player, partialTicks);
		float angle = 0.0F;
		for (int click : clicks) {
			float progress = Math.clamp((time - (click - TURN_TICKS)) / TURN_TICKS, 0.0F, 1.0F);
			float eased = 1.0F - (1.0F - progress) * (1.0F - progress); // frena al encajar
			angle += STEP_DEGREES * eased;
		}
		TeraOrbPath path = TeraOrbPath.of(animation);
		DynamaxRoutine dynamax = DynamaxRoutine.of(animation);
		ZMoveRoutine zMove = ZMoveRoutine.of(animation);
		if (clicks.length > 0 && (path != null || dynamax != null || zMove != null)) {
			int charge = path != null ? path.charge() : dynamax != null ? dynamax.charge() : zMove.aura();
			int release = path != null ? path.release() : dynamax != null ? dynamax.release() : zMove.release();
			// Mientras se tensa el arco, carga el cañón o crece el aura Z sigue girando: varias vueltas, y acaba como empezó para no dar un salto al final.
			float progress = Math.clamp((time - charge) / (release - charge), 0.0F, 1.0F);
			angle += (4 * 360.0F - STEP_DEGREES * clicks.length) * progress * progress * (3.0F - 2.0F * progress);
		}
		return angle % 360.0F;
	}
}
