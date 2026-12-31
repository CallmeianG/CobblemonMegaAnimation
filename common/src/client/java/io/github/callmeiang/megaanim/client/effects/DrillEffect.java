package io.github.callmeiang.megaanim.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * El taladro de luz de la victoria «¡Hasta el cielo!»: un cono verde con estrías en espiral que gira sobre el puño, crece
 * y sale disparado hacia arriba. Forma propia, dibujada en cada fotograma.
 */
final class DrillEffect {

	/** Aparece con el brazo ya en alto, termina de crecer y despega. */
	static final int APPEAR = 34;
	static final int GROWN = 62;
	static final int LAUNCH = 92;
	private static final int GONE = 106;

	static final float[] GREEN = {0.25F, 0.95F, 0.45F};
	static final float[] LIME = {0.72F, 1.0F, 0.5F};
	private static final float[] DEEP = {0.05F, 0.55F, 0.3F};

	private static final double HEIGHT = 3.4;
	private static final double RADIUS = 0.72;
	private static final int SIDES = 14;
	private static final int GROOVES = 3;
	private static final int PIECES = 26;

	private DrillEffect() {
	}

	static float size(float time) {
		return (float) Mth.smoothstep(Mth.clamp((time - APPEAR) / (GROWN - APPEAR), 0.0F, 1.0F)) * 0.85F + 0.15F;
	}

	static void render(BattleEndEffects.Scene scene, PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float partialTick) {
		float time = scene.age + partialTick;
		if (time < APPEAR || time >= GONE) {
			return;
		}
		float size = size(time);
		float flight = Math.max(0.0F, time - LAUNCH);
		Vec3 base = scene.joint(ActivatorAnchor.ORB_RIGHT_HAND, Math.min(time, LAUNCH), partialTick)
				.add(0.0, 0.38 + flight * flight * 0.16, 0.0).subtract(camera);
		double spin = time * 0.55;
		double height = HEIGHT * size * (1.0 + flight * 0.05);
		double radius = RADIUS * size;
		// Cuerpo: cada cara, un poco más clara u oscura según gira.
		Vec3 tip = base.add(0.0, height, 0.0);
		for (int i = 0; i < SIDES; i++) {
			double from = spin + Math.PI * 2.0 * i / SIDES;
			double to = spin + Math.PI * 2.0 * (i + 1) / SIDES;
			float light = 0.5F + 0.5F * (float) Math.sin(from - spin * 0.6);
			float[] color = {Mth.lerp(light, DEEP[0], GREEN[0]), Mth.lerp(light, DEEP[1], GREEN[1]), Mth.lerp(light, DEEP[2], GREEN[2])};
			Vec3 a = base.add(Math.cos(from) * radius, 0.0, Math.sin(from) * radius);
			Vec3 b = base.add(Math.cos(to) * radius, 0.0, Math.sin(to) * radius);
			quad(pose, buffer, a, b, tip, tip, color, 0.62F);
			quad(pose, buffer, b, a, base, base, color, 0.62F);
		}
		// Estrías: hélices que se cierran hacia la punta.
		for (int groove = 0; groove < GROOVES; groove++) {
			Vec3 previous = null;
			for (int i = 0; i <= PIECES; i++) {
				double up = (double) i / PIECES;
				double angle = spin * 1.6 + Math.PI * 2.0 * groove / GROOVES + up * 11.0;
				double out = radius * 1.05 * (1.0 - up);
				Vec3 at = base.add(Math.cos(angle) * out, height * up, Math.sin(angle) * out);
				if (previous != null) {
					float half = 0.075F * size * (1.0F - 0.6F * (float) up);
					EnergyBolts.ribbon(pose, buffer, previous, at, half, 0.0, LIME, 0.95F);
				}
				previous = at;
			}
		}
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] color, float alpha) {
		for (Vec3 at : new Vec3[] {a, b, c, d}) {
			buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color[0], color[1], color[2], alpha);
		}
	}
}
