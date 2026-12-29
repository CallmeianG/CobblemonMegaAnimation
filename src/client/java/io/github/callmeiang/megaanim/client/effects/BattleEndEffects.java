package io.github.callmeiang.megaanim.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Efectos de las animaciones de victoria ({@link VictoryEffects}) y derrota ({@link DefeatEffects}), en cada cliente que
 * las ve. Aquí está lo común: qué escenas hay en marcha y las piezas que usan los dos guiones.
 *
 * <p>Se paran en cuanto la animación se corta. Con las partículas apagadas en los ajustes no sale nada.</p>
 */
public final class BattleEndEffects {

	/** Las animaciones en marcha, por jugador. */
	private static final Map<UUID, Scene> SCENES = new HashMap<>();

	private BattleEndEffects() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(BattleEndEffects::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SCENES.clear());
		WorldRenderEvents.AFTER_ENTITIES.register(BattleEndEffects::render);
	}

	/** @param startTick tick de la animación desde el que se ve */
	public static void started(AbstractClientPlayer player, ResourceLocation animation, boolean victory, int startTick) {
		SCENES.put(player.getUUID(), new Scene(player, animation, victory, startTick));
	}

	private static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) {
			SCENES.clear();
			return;
		}
		if (!client.isPaused()) {
			SCENES.entrySet().removeIf(entry -> level.getPlayerByUUID(entry.getKey()) != entry.getValue().player
					|| !entry.getValue().tick());
		}
	}

	private static void render(WorldRenderContext context) {
		PoseStack matrices = context.matrixStack();
		if (SCENES.isEmpty() || matrices == null || context.consumers() == null) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.camera().getPosition();
		for (Scene scene : SCENES.values()) {
			if (!scene.particles()) {
				continue;
			}
			var buffer = context.consumers().getBuffer(RenderType.debugQuads());
			scene.bolts.render(matrices, buffer, camera, partialTick);
			if (scene.name.equals(VictoryEffects.DRILL)) {
				DrillEffect.render(scene, matrices.last(), buffer, camera, partialTick);
			}
		}
	}

	/** Una animación en marcha y las piezas con las que se hacen sus efectos. */
	static final class Scene {
		final Minecraft client = Minecraft.getInstance();
		final AbstractClientPlayer player;
		final ClientLevel level;
		final RandomSource random;
		final EnergyBolts bolts = new EnergyBolts();
		/** Nombre de la animación, p. ej. {@code victory_drill}. */
		final String name;
		private final ResourceLocation animation;
		private final boolean victory;
		/** Tick de la animación. */
		int age;

		private Scene(AbstractClientPlayer player, ResourceLocation animation, boolean victory, int startTick) {
			this.player = player;
			this.level = player.clientLevel;
			this.random = player.getRandom();
			this.animation = animation;
			this.name = animation.getPath();
			this.victory = victory;
			this.age = startTick;
		}

		private boolean particles() {
			return ClientSettings.particlesEnabled(AnimationGroups.of(player.getUUID()));
		}

		/** @return si sigue en marcha */
		private boolean tick() {
			if (!animation.equals(AnimationPlayer.currentAnimation(player))) {
				return false;
			}
			age++;
			bolts.tick();
			if (particles()) {
				if (victory) {
					VictoryEffects.tick(this);
				} else {
					DefeatEffects.tick(this);
				}
			}
			return true;
		}

		// ---- Momentos

		boolean at(int tick) {
			return age == tick;
		}

		boolean between(int from, int to) {
			return age >= from && age < to;
		}

		/** Cada {@code period} ticks dentro del tramo. */
		boolean every(int period, int from, int to) {
			return between(from, to) && (age - from) % period == 0;
		}

		// ---- Sitios

		Vec3 feet() {
			return player.position();
		}

		/** Punto respecto al jugador y a hacia dónde mira: derecha, arriba y delante, en bloques. */
		Vec3 near(double right, double up, double ahead) {
			return MegaKeyMomentEffects.worldPosition(player, new Vec3(right, up, ahead).scale(player.getScale()), 1.0F);
		}

		/** Dónde está ahora esa parte del cuerpo, según la animación. */
		Vec3 joint(ActivatorAnchor anchor) {
			return joint(anchor, age, 1.0F);
		}

		Vec3 joint(ActivatorAnchor anchor, float time, float partialTick) {
			Vec3 relative = AnimationPlayer.anchorPositionAt(animation, time, anchor);
			return relative == null ? player.getPosition(partialTick).add(0.0, 1.2, 0.0)
					: MegaKeyMomentEffects.worldPosition(player, relative, partialTick);
		}

		Vec3 rightHand() {
			return joint(ActivatorAnchor.ORB_RIGHT_HAND);
		}

		Vec3 leftHand() {
			return joint(ActivatorAnchor.ORB_LEFT_HAND);
		}

		Vec3 chest() {
			return joint(ActivatorAnchor.CHEST);
		}

		Vec3 headTop() {
			return joint(ActivatorAnchor.HEAD_TOP);
		}

		double spread(double size) {
			return (random.nextDouble() - 0.5) * 2.0 * size;
		}

		// ---- Piezas

		/** Partícula del juego. */
		void vanilla(ParticleOptions type, Vec3 at, double dx, double dy, double dz) {
			level.addParticle(type, at.x, at.y, at.z, dx, dy, dz);
		}

		void shape(SimpleParticleType type, int ticks, float size, MegaShapeParticle.Path path, float[]... gradient) {
			DynamaxParticles.shape(client, type, ticks, size, path, gradient);
		}

		/** Estallido redondo; el último color de cada pieza es el primero de la paleta. */
		void burst(Vec3 at, int count, double reach, float size, float[]... palette) {
			DynamaxParticles.burst(client, at, count, reach, size, random, i -> palette[i % palette.length], palette[0]);
		}

		void ring(Vec3 at, double radius, float size, float[]... palette) {
			DynamaxParticles.ringToCamera(client, at, radius, 20 + (int) (radius * 14.0), 13, size, i -> palette[i % palette.length], palette[0]);
		}

		void groundWave(double radius, int dust, float[]... palette) {
			DynamaxParticles.groundWave(client, level, feet(), radius, dust, random, i -> palette[i % palette.length], palette[0]);
		}

		/** Llamas alrededor del jugador, más bajas por delante para que se le vea. */
		void aura(int flames, double height, float size, float[]... palette) {
			Vec3 feet = feet();
			Vec3 toCamera = client.gameRenderer.getMainCamera().getPosition().subtract(feet).multiply(1.0, 0.0, 1.0).normalize();
			for (int i = 0; i < flames; i++) {
				double angle = random.nextDouble() * Math.PI * 2.0;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				boolean before = out.dot(toCamera) > 0.15;
				double radius = 0.65 + random.nextDouble() * 0.3;
				double rise = before ? height * 0.25 : height * (0.4 + random.nextDouble() * 0.6);
				double wave = random.nextDouble() * Math.PI * 2.0;
				shape(i % 5 == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 11 + random.nextInt(5), before ? size * 0.5F : size, life -> {
					double in = radius * (1.0 - life * 0.45) + Math.sin(wave + life * 6.0) * 0.07;
					return feet.add(out.x * in, 0.05 + life * rise, out.z * in);
				}, palette[0], palette[random.nextInt(palette.length)], palette[palette.length - 1]);
			}
		}

		/** Papelillo que sale disparado de un punto y cae revoloteando. */
		void confetti(Vec3 from, int count, double up, double wide) {
			for (int i = 0; i < count; i++) {
				float[] color = CONFETTI_COLORS[random.nextInt(CONFETTI_COLORS.length)];
				double dx = spread(wide);
				double dz = spread(wide);
				double rise = up * (0.6 + random.nextDouble() * 0.6);
				double wave = random.nextDouble() * 6.0;
				double floor = feet().y + 0.03;
				shape(MegaParticles.CONFETTI, 46 + random.nextInt(26), 0.07F + random.nextFloat() * 0.03F, life -> {
					double out = DynamaxParticles.slowing(Math.min(1.0F, life * 1.6F));
					double y = from.y + rise * 4.0 * life * (1.0 - life) - 3.2 * life * life;
					return new Vec3(from.x + dx * out + Math.sin(wave + life * 14.0) * 0.12, Math.max(floor, y),
							from.z + dz * out + Math.cos(wave + life * 12.0) * 0.12);
				}, color);
			}
		}

		/** Cohete que sube y estalla. */
		void firework(Vec3 from, double up, float[] color) {
			Vec3 to = from.add(0.0, up, 0.0);
			for (int i = 0; i < 5; i++) {
				double late = i * 0.05;
				shape(MegaParticles.MEGA_FLASH, 10 + i, 0.1F - i * 0.015F, life -> from.lerp(to, Math.max(0.0, life - late)), MegaColors.WHITE, color);
			}
			for (int i = 0; i < 40; i++) {
				Vec3 out = DynamaxParticles.direction(random).scale(1.5 + random.nextDouble() * 0.5);
				boolean star = i % 4 == 0;
				// Espera quieta arriba mientras sube el cohete, y entonces se abre.
				shape(star ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 34, star ? 0.16F : 0.1F, life -> {
					float open = Math.max(0.0F, (life - 0.3F) / 0.7F);
					return open <= 0.0F ? from.lerp(to, life / 0.3F)
							: to.add(out.scale(DynamaxParticles.slowing(open))).add(0.0, -0.9 * open * open, 0.0);
				}, MegaColors.WHITE, color, color);
			}
		}

		/** Gota que sale de un punto y cae en arco. */
		void drop(Vec3 from, Vec3 speed, int ticks, float size, float[] color) {
			double floor = feet().y + 0.03;
			shape(MegaParticles.TEAR, ticks, size, life -> {
				double t = life * ticks / 20.0;
				return new Vec3(from.x + speed.x * t, Math.max(floor, from.y + speed.y * t - 5.0 * t * t), from.z + speed.z * t);
			}, MegaColors.WHITE, color, color);
		}

		/** Nube encima de la cabeza. */
		void cloud(double up, double width, float[]... palette) {
			Vec3 center = headTop().add(0.0, up, 0.0);
			for (int i = 0; i < 3; i++) {
				Vec3 at = center.add(spread(width), spread(0.12), spread(width * 0.6));
				shape(MegaParticles.MEGA_BUBBLE, 16, 0.2F + random.nextFloat() * 0.08F, life -> at, palette[random.nextInt(palette.length)]);
			}
		}

		/** Símbolo que salta de un punto hacia la cámara y se queda un momento. */
		void pop(SimpleParticleType type, Vec3 at, int ticks, float size, float[]... gradient) {
			shape(type, ticks, size, life -> at.add(0.0, 0.18 * DynamaxParticles.slowing(life), 0.0), gradient);
		}
	}

	private static final float[][] CONFETTI_COLORS = {{1.0F, 0.27F, 0.33F}, {1.0F, 0.78F, 0.2F}, {0.3F, 0.85F, 0.42F},
			{0.27F, 0.62F, 1.0F}, {0.86F, 0.4F, 1.0F}, {1.0F, 1.0F, 1.0F}};
}
