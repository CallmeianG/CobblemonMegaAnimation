package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Efectos de la broma del 67 en la mega. Sustituyen a la esfera de luz y al símbolo: un 6 y un 7 botan sobre las manos,
 * que repiten el gesto hasta que el Pokémon cambia de forma; entonces los lanza al cielo y arriba forman un «67».
 *
 * <p>Los pone en marcha {@link MegaKeyMomentEffects}. Van con el tick de la animación, no con un reloj propio: así
 * siguen el gesto también mientras se repite. En la tera, los números los lleva {@link TeraEffects}.</p>
 */
final class SixSevenEffects {

	private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "six_seven");
	/** Las manos lanzan los números; la pausa se repite antes de este tick, así que solo llega tras la transformación. */
	private static final int THROW = 39;

	private static final Map<UUID, Scene> SCENES = new HashMap<>();

	private SixSevenEffects() {
	}

	static boolean isJoke(ResourceLocation animation) {
		return ANIMATION.equals(animation);
	}

	static void started(AbstractClientPlayer player) {
		stop(player.getUUID());
		SCENES.put(player.getUUID(), new Scene());
	}

	/** El jugador empieza otra animación: los números que lleve se apagan. */
	static void stop(UUID player) {
		Scene previous = SCENES.remove(player);
		if (previous != null) {
			previous.digits.drop();
		}
	}

	static void clear() {
		SCENES.clear();
	}

	static void tick(Minecraft client, ClientLevel level) {
		Iterator<Map.Entry<UUID, Scene>> it = SCENES.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Scene> entry = it.next();
			Scene scene = entry.getValue();
			if (!(level.getPlayerByUUID(entry.getKey()) instanceof AbstractClientPlayer player)
					|| !ANIMATION.equals(AnimationPlayer.currentAnimation(player))) {
				scene.digits.drop();
				it.remove();
			} else if (!scene.tick(client, player)) {
				it.remove();
			}
		}
	}

	/** Una mega de broma en marcha. */
	private static final class Scene {
		private final SixSevenDigits digits = new SixSevenDigits(MegaColors.MAGENTA, MegaColors.CYAN);
		private final ChargeEffect charge = new ChargeEffect();
		private int lastTick = -1;

		/** @return si sigue en marcha */
		private boolean tick(Minecraft client, AbstractClientPlayer player) {
			int tick = (int) AnimationPlayer.currentTime(player, 0.0F);
			Vec3 right = AnimationPlayer.anchorPosition(player, ActivatorAnchor.ORB_RIGHT_HAND);
			Vec3 left = AnimationPlayer.anchorPosition(player, ActivatorAnchor.ORB_LEFT_HAND);
			if (tick < SixSevenDigits.APPEAR || right == null || left == null) {
				return true;
			}
			boolean particles = ClientSettings.particlesEnabled(AnimationGroups.of(player.getUUID()));
			RandomSource random = player.getRandom();
			right = MegaKeyMomentEffects.worldPosition(player, right, 1.0F);
			left = MegaKeyMomentEffects.worldPosition(player, left, 1.0F);
			Vec3 middle = right.lerp(left, 0.5).add(0.0, 0.3, 0.0);
			if (particles) {
				digits.overHands(client, right, left);
			}
			if (particles && tick != lastTick) {
				digits.beat(client, tick, random);
			}
			lastTick = tick;
			if (tick >= THROW) {
				if (particles) {
					digits.confetti(client, middle, 14, 0.3, random);
					MegaKeyMomentEffects.finale(player, middle, new SixSevenSymbol(digits));
				}
				return false;
			}
			if (particles && tick >= SixSevenDigits.FIRST_BEAT + 2 * SixSevenDigits.BEAT_TICKS) {
				charge.tick(client, player.position(), middle, random);
			}
			return true;
		}
	}

	/** El 6 y el 7 suben desde las manos, se juntan sobre la cabeza y siguen botando un rato. */
	static final class SixSevenSymbol {
		private static final float SIZE = 0.62F;
		private static final int STAY_TICKS = 56;

		private final SixSevenDigits digits;
		private final Vec3[] from;
		private int age;

		private SixSevenSymbol(SixSevenDigits digits) {
			this.digits = digits;
			this.from = digits.positions();
		}

		/** @return si sigue en marcha */
		boolean tick(Minecraft client, Vec3 top, RandomSource random) {
			age++;
			int rise = SpiralEffect.RISE_TICKS;
			if (age < rise) {
				float along = (float) age / rise;
				float eased = 1.0F - (float) Math.pow(1.0F - along, 3.0);
				digits.together(client, from, top, 0.25F + (SIZE - 0.25F) * along, eased);
				return true;
			}
			int since = age - rise;
			if (since == 0) {
				digits.confetti(client, top, 22, 0.32, random);
			}
			if (since >= STAY_TICKS) {
				digits.drop();
				return false;
			}
			// Al juntarse da un golpe de tamaño y luego se queda en el suyo.
			float punch = 1.0F + 0.35F * Math.max(0.0F, 1.0F - since / 7.0F);
			digits.bobbing(client, top, SIZE * punch, (float) (Math.PI * since / SixSevenDigits.BEAT_TICKS));
			return true;
		}
	}
}
