package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Emblema del final hecho de puntos ({@link MegaDotParticle}): una piedra encima del jugador.
 *
 * <p><b>Solo de respaldo:</b> el final usa el símbolo de Mega Showdown ({@link MsdMegaSymbol}); este emblema sale
 * únicamente si ese efecto no se puede lanzar.</p>
 *
 * <p><b>Diseño propio</b>, inspirado en la idea de las megapiedras (una esfera con dos colores enroscados), sin copiar
 * ninguna textura ni el símbolo oficial de la Mega Evolución:</p>
 * <ul>
 *   <li>círculo de puntos con borde dorado;</li>
 *   <li>dentro, rosa y celeste (los colores de las espirales: entrenador y Pokémon) separados por una curva en S
 *       inclinada;</li>
 *   <li>un brillo blanco arriba a la izquierda.</li>
 * </ul>
 * <p>La forma se calcula aquí ({@link #buildShape}), no viene de una textura. Los puntos salen de {@code from} (donde
 * se juntan las espirales) y se abren hasta su sitio, cada uno con un pequeño retraso. El dibujo mira siempre a la
 * cámara de quien lo ve, sube despacio y al final se apaga.</p>
 */
final class EmblemEffect {

	/** Radio del círculo, en puntos. */
	private static final int RADIUS = 6;
	/** Distancia entre puntos vecinos, en bloques: la piedra mide unos 0,75 bloques de ancho. */
	private static final double SPACING = 0.06;
	private static final int FORM_TICKS = 10;
	private static final int MAX_DELAY_TICKS = 5;
	private static final int LIFETIME = 52;
	private static final int FADE_TICKS = 12;
	private static final double RISE_PER_TICK = 0.006;

	private static final float[] WHITE = {1.0F, 1.0F, 1.0F};
	private static final double HALF_SQRT_2 = Math.sqrt(0.5);

	/** Un punto de la forma: posición en el plano (en puntos; x a la derecha, y arriba) y aspecto. */
	private record ShapeDot(int x, int y, float[] color, float size, float opacity) {
	}

	private record Dot(MegaDotParticle particle, ShapeDot shape, int delay) {
	}

	private static final List<ShapeDot> SHAPE = buildShape();

	private final List<Dot> dots = new ArrayList<>();
	private final Vec3 from;
	private final Vec3 center;
	private int age;

	/**
	 * @param from   de dónde salen los puntos
	 * @param center centro de la piedra
	 */
	EmblemEffect(Minecraft client, Vec3 from, Vec3 center, RandomSource random) {
		this.from = from;
		this.center = center;
		for (ShapeDot shape : SHAPE) {
			MegaDotParticle particle = OrbEffect.spawn(client, from);
			if (particle != null) {
				dots.add(new Dot(particle, shape, random.nextInt(MAX_DELAY_TICKS + 1)));
			}
		}
	}

	/**
	 * Calcula la piedra: borde en el anillo exterior, brillo arriba a la izquierda y, dentro, una división en S como
	 * la de un yin-yang (dos semicírculos), girada -45° para que la S quede inclinada.
	 */
	private static List<ShapeDot> buildShape() {
		List<ShapeDot> shape = new ArrayList<>();
		double edge = RADIUS + 0.3;
		double inner = RADIUS - 0.7;
		for (int y = -RADIUS; y <= RADIUS; y++) {
			for (int x = -RADIUS; x <= RADIUS; x++) {
				double distance = Math.sqrt(x * x + y * y);
				if (distance > edge) {
					continue;
				}
				if (distance > inner) {
					shape.add(new ShapeDot(x, y, MegaColors.GOLD, 0.045F, 1.0F));
					continue;
				}
				if (isHighlight(x, y)) {
					shape.add(new ShapeDot(x, y, WHITE, 0.05F, 1.0F));
					continue;
				}
				// Coordenadas en un círculo de radio 1, giradas -45°: la S queda como una onda diagonal, rosa arriba y
				// celeste abajo.
				double u = x / inner;
				double v = y / inner;
				double ru = (u - v) * HALF_SQRT_2;
				double rv = (u + v) * HALF_SQRT_2;
				boolean inUpper = ru * ru + (rv - 0.5) * (rv - 0.5) < 0.25;
				boolean inLower = ru * ru + (rv + 0.5) * (rv + 0.5) < 0.25;
				boolean pink = inUpper || (ru < 0 && !inLower);
				// Cerca del borde, un poco más tenue: da volumen.
				float opacity = distance > inner - 1.2 ? 0.75F : 1.0F;
				shape.add(new ShapeDot(x, y, pink ? MegaColors.PINK : MegaColors.CYAN, 0.04F, opacity));
			}
		}
		return List.copyOf(shape);
	}

	/** Brillo: tres puntos arriba a la izquierda. */
	private static boolean isHighlight(int x, int y) {
		return (x == -2 && y == 3) || (x == -3 && y == 2) || (x == -2 && y == 2);
	}

	/** @return si sigue en marcha */
	boolean tick(Minecraft client) {
		age++;
		if (age > LIFETIME) {
			cancel();
			return false;
		}
		// La derecha de la cámara (solo el giro horizontal): el dibujo queda de frente a quien mira.
		float yaw = client.gameRenderer.getMainCamera().getYRot() * Mth.DEG_TO_RAD;
		double rightX = -Mth.cos(yaw);
		double rightZ = -Mth.sin(yaw);
		double rise = age * RISE_PER_TICK;
		int left = LIFETIME - age;
		float fade = left < FADE_TICKS ? (float) left / FADE_TICKS : 1.0F;
		for (Dot dot : dots) {
			float t = Mth.clamp((float) (age - dot.delay()) / FORM_TICKS, 0.0F, 1.0F);
			float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
			double right = dot.shape().x() * SPACING;
			double up = dot.shape().y() * SPACING;
			double targetX = center.x + rightX * right;
			double targetY = center.y + up + rise;
			double targetZ = center.z + rightZ * right;
			dot.particle().place(Mth.lerp(eased, from.x, targetX), Mth.lerp(eased, from.y, targetY),
					Mth.lerp(eased, from.z, targetZ));
			float[] color = dot.shape().color();
			dot.particle().look(color[0], color[1], color[2], dot.shape().size(), dot.shape().opacity() * fade);
		}
		return true;
	}

	/** Apaga todos los puntos ya. */
	void cancel() {
		for (Dot dot : dots) {
			dot.particle().dismiss(2, 0.0, 0.0, 0.0);
		}
	}
}
