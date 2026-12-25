package io.github.callmeiang.megaanim.client.effects;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.OmniDial;
import io.github.callmeiang.megaanim.client.TeraOrbInHand;
import io.github.callmeiang.megaanim.client.TeraOrbPath;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Efectos de la teracristalización, en cada cliente que ve la animación, con el color del teratipo:
 *
 * <ol>
 *   <li><b>Coger la esfera:</b> unas chispas al sacarla del cinturón.</li>
 *   <li><b>Carga:</b> brazos de estrellas en espiral, como una galaxia, que la esfera absorbe.</li>
 *   <li><b>Destello:</b> la esfera se enciende, con un aro de luz y rayos.</li>
 *   <li><b>Lanzamiento:</b> la esfera (el objeto de verdad) vuela en arco hasta el Pokémon y deja estela.</li>
 *   <li><b>Impacto:</b> destello y anillo en el suelo; ahí empieza el cristal de Mega Showdown.</li>
 *   <li><b>El cristal se rompe:</b> fragmentos y un anillo arcoíris, cuando el Pokémon pierde el aspecto
 *       {@value #CRYSTAL_ASPECT} que le pone Mega Showdown.</li>
 * </ol>
 * Con el Omniaro no hay esfera: el aro despliega un arco de luz y lanza una flecha de cristal. En la broma del 67
 * tampoco: se lanzan los números ({@link SixSevenDigits}).
 *
 * <p>Los tiempos están en {@link TeraOrbPath}. Con las partículas desactivadas en los ajustes solo se ve volar la
 * esfera.
 */
public final class TeraEffects {

	/** Aspecto que Mega Showdown pone al Pokémon mientras está dentro del cristal. */
	private static final String CRYSTAL_ASPECT = "play_tera";
	/** Si el cristal no aparece en este tiempo tras el impacto, no se espera más. */
	private static final int CRYSTAL_START_TIMEOUT = 40;
	/**
	 * Ticks que el cristal se ve desde que aparece el aspecto. El aviso de que lo pierde llega un poco después de que
	 * deje de dibujarse: con esto los fragmentos salen a la vez que desaparece.
	 */
	private static final int CRYSTAL_TICKS = 58;
	/** Tope de la espera hasta que el cristal se rompe. */
	private static final int CRYSTAL_TIMEOUT = 160;
	/** Lo que sigue la cámara al Pokémon tras el impacto: cristal (3 s) y un momento para verlo. */
	private static final int CAMERA_AFTER_HIT = 90;

	private static final int GALAXY_ARMS = 4;
	private static final int GALAXY_TICKS = 18;
	private static final double GALAXY_RADIUS = 2.0;
	private static final double GALAXY_TURN = 4.0;
	private static final double ARC_HEIGHT = 0.9;

	/** Medidas de la flecha de cristal y del arco del Omniaro, en bloques. */
	private static final float ARROW_LENGTH = 0.42F;
	private static final float ARROW_WIDTH = 0.12F;
	private static final double BOW_HEIGHT = 1.0;
	private static final double BOW_CURVE = 0.5;
	private static final int BOW_OPEN_TICKS = 9;

	private static final Map<UUID, Scene> SCENES = new HashMap<>();

	private TeraEffects() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(TeraEffects::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SCENES.clear());
		WorldRenderEvents.AFTER_ENTITIES.register(TeraEffects::renderOrbs);
	}

	/** Empieza los efectos de la animación que el jugador acaba de empezar. */
	public static void started(AbstractClientPlayer player, String teraType, int pokemonEntityId) {
		ResourceLocation animation = AnimationPlayer.currentAnimation(player);
		TeraOrbPath path = animation == null ? null : TeraOrbPath.of(animation);
		if (path == null) {
			return;
		}
		SCENES.put(player.getUUID(), new Scene(player.getUUID(), animation, path, TeraColors.of(teraType), pokemonEntityId));
		if (player == Minecraft.getInstance().player
				&& player.clientLevel.getEntity(pokemonEntityId) instanceof PokemonEntity pokemon) {
			CinematicCamera.followPokemon(pokemon, crystalScale(pokemon), path.release(), path.hit() + CAMERA_AFTER_HIT);
		}
	}

	/** Mega Showdown dibuja el cristal con el tamaño del modelo del Pokémon. */
	private static double crystalScale(PokemonEntity pokemon) {
		double scale = pokemon.getPokemon().getForm().getBaseScale() * pokemon.getPokemon().getScaleModifier();
		return Math.clamp(scale, 0.3, 2.5);
	}

	private static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) {
			SCENES.clear();
			return;
		}
		if (!client.isPaused()) {
			SCENES.entrySet().removeIf(entry -> !(level.getPlayerByUUID(entry.getKey()) instanceof AbstractClientPlayer player)
					|| !entry.getValue().tick(client, level, player));
		}
	}

	/** Dibuja las esferas desde que salen del cinturón hasta que llegan al Pokémon. */
	private static void renderOrbs(WorldRenderContext context) {
		PoseStack matrices = context.matrixStack();
		if (SCENES.isEmpty() || matrices == null || context.consumers() == null) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.camera().getPosition();
		for (Scene scene : SCENES.values()) {
			if (scene.digits != null) {
				continue; // los números son partículas
			}
			float time = scene.age + partialTick;
			Vec3 at = scene.orbPosition(context.world(), time, partialTick);
			if (at == null) {
				continue;
			}
			at = at.subtract(camera);
			matrices.pushPose();
			matrices.translate(at.x, at.y, at.z);
			float spin = scene.spin(time);
			if (scene.path.arrow()) {
				scene.renderArrow(matrices, context.consumers().getBuffer(RenderType.debugQuads()), time, spin, partialTick);
				matrices.popPose();
				continue;
			}
			matrices.mulPose(Axis.YP.rotationDegrees(spin));
			matrices.mulPose(Axis.XP.rotationDegrees(spin * 1.4F));
			matrices.scale(0.5F, 0.5F, 0.5F);
			Minecraft.getInstance().getItemRenderer().renderStatic(scene.orb, ItemDisplayContext.FIXED,
					LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, matrices, context.consumers(), context.world(), 0);
			matrices.popPose();
		}
	}

	/** Una tera en marcha. */
	private static final class Scene {
		private final UUID playerId;
		private final ResourceLocation animation;
		private final TeraOrbPath path;
		private final TeraColors colors;
		private final int pokemonEntityId;
		private final ItemStack orb = new ItemStack(BuiltInRegistries.ITEM.get(TeraOrbInHand.TERA_ORB));
		/** Números de la broma del 67, o {@code null} en las demás. */
		private final SixSevenDigits digits;
		/** Dónde estaban el 6 y el 7 al empezar a juntarse. */
		private Vec3[] digitsFrom;
		private int age;
		/** Dónde está ahora la esfera en la mano; las estrellas de la espiral la siguen. */
		private Vec3 hand;
		/** Altura del suelo del jugador, de donde sale la energía de {@link TeraOrbPath.Charge#RISE}. */
		private double ground;
		/** Muñeca del Omniaro y mano de la cuerda; solo con la flecha. */
		private Vec3 wrist;
		private Vec3 stringHand;
		/** Salida del lanzamiento (nula hasta entonces) y destino si no hay Pokémon. */
		private Vec3 from;
		private Vec3 fallbackTarget;
		/** Ticks que lleva puesto el cristal; 0 si aún no ha aparecido. */
		private int crystalTicks;

		private Scene(UUID playerId, ResourceLocation animation, TeraOrbPath path, TeraColors colors, int pokemonEntityId) {
			this.playerId = playerId;
			this.animation = animation;
			this.path = path;
			this.colors = colors;
			this.pokemonEntityId = pokemonEntityId;
			this.digits = path.style() == TeraOrbPath.Charge.SIX_SEVEN ? new SixSevenDigits(colors.pick(0), colors.pick(1)) : null;
		}

		/** @return si sigue en marcha */
		private boolean tick(Minecraft client, ClientLevel level, AbstractClientPlayer player) {
			age++;
			RandomSource random = player.getRandom();
			boolean particles = ClientSettings.particlesEnabled(AnimationGroups.of(playerId));
			if (age <= path.release()) {
				if (!animation.equals(AnimationPlayer.currentAnimation(player))) {
					return false; // se cortó antes de lanzarla
				}
				Vec3 relative = path.position(animation, age);
				if (relative == null) {
					return false;
				}
				hand = MegaKeyMomentEffects.worldPosition(player, relative, 1.0F);
				fallbackTarget = player.position().add(Vec3.directionFromRotation(0.0F, player.yBodyRot).scale(4.0))
						.add(0.0, 0.8, 0.0);
				if (age == path.release()) {
					from = hand;
				}
				if (digits != null && age >= path.grab()) {
					holdDigits(client, player, particles, random);
				}
				if (path.arrow()) {
					wrist = joint(player, ActivatorAnchor.RIGHT_WRIST);
					stringHand = joint(player, ActivatorAnchor.ORB_LEFT_HAND);
					if (wrist == null || stringHand == null) {
						return false;
					}
					if (particles) {
						dial(client, random);
					}
				}
				ground = player.getY() + 0.1;
				if (particles) {
					inHand(client, random);
				}
				return true;
			}
			if (age <= path.hit()) {
				if (digits != null) {
					if (age == path.hit()) {
						digits.drop();
					} else {
						// Por delante de la estela, de la onda y del propio Pokémon: tiene que leerse.
						digits.together(client, null, OrbEffect.towardsCamera(client, flight(age, 1.0F), 1.2), 0.6F, 1.0F);
					}
				}
				if (particles) {
					trail(client, random);
					if (age == path.hit()) {
						impact(client, random);
					}
				}
				return true;
			}
			return waitForCrystal(client, level, random, particles);
		}

		/** El 6 y el 7 botan sobre las manos y, tras el último bote, se juntan delante del pecho. */
		private void holdDigits(Minecraft client, AbstractClientPlayer player, boolean particles, RandomSource random) {
			if (age <= SixSevenDigits.LAST_BEAT) {
				Vec3 right = joint(player, ActivatorAnchor.ORB_RIGHT_HAND);
				Vec3 left = joint(player, ActivatorAnchor.ORB_LEFT_HAND);
				if (right != null && left != null) {
					digits.overHands(client, right, left);
					if (particles) {
						digits.beat(client, age, random);
					}
				}
				digitsFrom = digits.positions();
				return;
			}
			float along = Math.min(1.0F, (float) (age - SixSevenDigits.LAST_BEAT) / (path.flash() - SixSevenDigits.LAST_BEAT));
			Vec3 center = OrbEffect.towardsCamera(client, hand.add(0.0, 0.2, 0.0));
			digits.together(client, digitsFrom, center, 0.25F + 0.15F * along, along * along);
		}

		private Vec3 joint(AbstractClientPlayer player, ActivatorAnchor anchor) {
			Vec3 relative = AnimationPlayer.anchorPositionAt(animation, age, anchor);
			return relative == null ? null : MegaKeyMomentEffects.worldPosition(player, relative, 1.0F);
		}

		/** Chispas de la ruleta del Omniaro; el último clic, el que elige la tera, ya lleva los colores del teratipo. */
		private void dial(Minecraft client, RandomSource random) {
			int[] clicks = OmniDial.clicks(animation);
			for (int i = 0; i < clicks.length; i++) {
				if (age == clicks[i]) {
					boolean chosen = i == clicks.length - 1;
					OmniDialEffect.click(client, wrist, chosen, random);
					if (chosen) {
						sparks(client, wrist, 14, 0.14, 0.09F, random);
					}
				}
			}
		}

		/** Dónde se dibuja la esfera, o {@code null} si está en el cinturón o ya llegó. */
		private Vec3 orbPosition(ClientLevel level, float time, float partialTick) {
			if (time >= path.hit()) {
				return null;
			}
			if (from != null) {
				return flight(time, partialTick);
			}
			if (time < path.grab() || !(level.getPlayerByUUID(playerId) instanceof AbstractClientPlayer player)) {
				return null;
			}
			Vec3 relative = path.position(animation, time);
			return relative == null ? null : MegaKeyMomentEffects.worldPosition(player, relative, partialTick);
		}

		/** Giro de la esfera: quieta en la mano, y cada vez más rápido al cargarse y al volar. */
		private float spin(float time) {
			float charging = Math.max(0.0F, Math.min(time, path.flash()) - path.charge());
			float flying = Math.max(0.0F, time - path.release());
			return charging * charging * 0.35F + flying * 45.0F;
		}

		/** Flecha: un cristal alargado que crece al tensar, apunta al Pokémon y gira sobre sí mismo. */
		private void renderArrow(PoseStack matrices, VertexConsumer buffer, float time, float spin, float partialTick) {
			Vec3 at = from == null ? hand : flight(time, partialTick);
			Vec3 aim = target(partialTick).subtract(at);
			Vector3f to = aim.lengthSqr() < 1.0E-4 ? new Vector3f(0.0F, 0.0F, 1.0F) : aim.toVector3f().normalize();
			matrices.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, 1.0F), to));
			matrices.mulPose(Axis.ZP.rotationDegrees(spin));
			float grown = Math.clamp((time - path.charge()) / (path.flash() - path.charge()), 0.0F, 1.0F);
			float scale = time >= path.flash() ? 1.25F : 0.15F + 0.85F * grown;
			crystal(matrices.last(), buffer, scale, 1.0F);
			crystal(matrices.last(), buffer, scale * 1.35F, 0.28F); // halo
		}

		/** Ocho caras planas, cada una de un tono: dos pirámides unidas por la base, a lo largo del eje Z. */
		private void crystal(PoseStack.Pose pose, VertexConsumer buffer, float scale, float alpha) {
			float w = ARROW_WIDTH * scale;
			for (int face = 0; face < 8; face++) {
				double a = Math.PI / 2.0 * (face % 4);
				double b = a + Math.PI / 2.0;
				boolean front = face < 4;
				float tip = ARROW_LENGTH * scale * (front ? 1.0F : -1.0F);
				float base = ARROW_LENGTH * scale * 0.3F; // más afilada por detrás: la punta es corta
				float[] color = colors.pick(face + face / 4);
				float white = face % 4 == 0 ? 0.65F : face % 4 == 1 ? 0.25F : 0.05F;
				float r = color[0] + (1.0F - color[0]) * white;
				float g = color[1] + (1.0F - color[1]) * white;
				float bl = color[2] + (1.0F - color[2]) * white;
				float ax = (float) Math.cos(a) * w;
				float ay = (float) Math.sin(a) * w;
				float bx = (float) Math.cos(b) * w;
				float by = (float) Math.sin(b) * w;
				buffer.addVertex(pose, ax, ay, base).setColor(r, g, bl, alpha);
				buffer.addVertex(pose, bx, by, base).setColor(r, g, bl, alpha);
				buffer.addVertex(pose, 0.0F, 0.0F, tip).setColor(r, g, bl, alpha);
				buffer.addVertex(pose, 0.0F, 0.0F, tip).setColor(r, g, bl, alpha);
			}
		}

		private void inHand(Minecraft client, RandomSource random) {
			if (age == path.grab()) {
				sparks(client, hand, 8, 0.07, 0.07F, random);
			}
			if (age > path.grab() && age % 2 == 0) {
				// Brillo que se queda atrás mientras la esfera se mueve.
				shape(client, MegaParticles.MEGA_STAR, hand.add(jitter(random, 0.2)), Vec3.ZERO, 10, 0.05F,
						MegaColors.WHITE, colors.pick(age / 2));
			}
			// Las últimas estrellas llegan a la esfera justo en el destello.
			if (age >= path.charge() && age <= path.flash() - GALAXY_TICKS / 2) {
				switch (path.style()) {
					case GALAXY -> galaxy(client, random);
					case ORBIT -> orbit(client, random);
					case RISE -> rise(client, random);
					case BOW, SIX_SEVEN -> gather(client, random);
				}
			}
			if (path.style() == TeraOrbPath.Charge.BOW && age >= path.charge() && age < path.release()) {
				bow(client);
			}
			if (age == path.flash()) {
				flash(client, random);
			}
			if (age == path.release() && path.strike()) {
				shockwave(client, random);
			}
		}

		/** Tres aros inclinados de estrellas que giran cada vez más rápido y se cierran sobre la esfera. */
		private void orbit(Minecraft client, RandomSource random) {
			for (int ring = 0; ring < 3; ring++) {
				float tilt = (float) (Math.PI / 3.0 * ring + 0.4);
				float turn = (float) (Math.PI * 2.0 / 3.0 * ring);
				for (int i = 0; i < 3; i++) {
					double start = age * 0.45 + Math.PI * 2.0 * i / 3.0 + ring;
					MegaShapeParticle.Path orbitPath = life -> {
						double angle = start + life * 3.0 + life * life * 4.0;
						double radius = 1.15 * Math.pow(1.0 - life, 0.7);
						return hand.add(new Vec3(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius).xRot(tilt).yRot(turn));
					};
					follow(client, orbitPath, i == 0 && random.nextInt(3) == 0, ring, random);
				}
			}
		}

		/** Energía que sale del suelo alrededor del jugador y sube en hélice hasta la esfera. */
		private void rise(Minecraft client, RandomSource random) {
			for (int strand = 0; strand < 5; strand++) {
				for (int i = 0; i < 2; i++) {
					double start = age * 0.14 + Math.PI * 2.0 * strand / 5.0 + random.nextDouble() * 0.2;
					double reach = 1.5 + random.nextDouble() * 0.3;
					MegaShapeParticle.Path risePath = life -> {
						double angle = start + life * 3.2;
						double radius = reach * (1.0 - life * life);
						double height = Math.pow(life, 1.3);
						return new Vec3(hand.x + Math.cos(angle) * radius, ground + (hand.y - ground) * height,
								hand.z + Math.sin(angle) * radius);
					};
					follow(client, risePath, i == 0 && random.nextInt(3) == 0, strand, random);
				}
			}
		}

		/** Arco de luz que se abre desde el Omniaro y cuerda de sus puntas a la otra mano. Se redibuja en cada tick. */
		private void bow(Minecraft client) {
			double open = Math.min(1.0, (age - path.charge() + 1.0) / BOW_OPEN_TICKS);
			int limb = 12;
			for (int i = -limb; i <= limb; i++) {
				double along = i / (double) limb;
				float size = 0.085F - 0.04F * (float) Math.abs(along);
				bowDot(client, () -> bowPoint(along * open), size, colors.pick(i / 3), colors.pick(i / 3));
			}
			int string = 9;
			for (int side = -1; side <= 1; side += 2) {
				int end = side;
				for (int i = 1; i <= string; i++) {
					double along = i / (double) string;
					bowDot(client, () -> bowPoint(end * open).lerp(stringHand, along), 0.035F, MegaColors.WHITE, colors.accent);
				}
			}
		}

		/** Punto del arco: 0 en la muñeca, 1 y -1 en las puntas, que se curvan hacia el jugador. */
		private Vec3 bowPoint(double along) {
			Vec3 aim = target(1.0F).subtract(wrist).normalize();
			Vec3 side = aim.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = side.cross(aim);
			return wrist.add(aim.scale(0.2 - along * along * BOW_CURVE)).add(up.scale(along * BOW_HEIGHT));
		}

		/** Punto de luz de un par de ticks que sigue al brazo mientras dura. */
		private static void bowDot(Minecraft client, Supplier<Vec3> at, float size, float[]... gradient) {
			MegaShapeParticle dot = MegaShapeParticle.spawn(client, MegaParticles.MEGA_FLASH, at.get(), Vec3.ZERO);
			if (dot != null) {
				dot.colors(gradient).shape(3, size, 0.0F, 0.9F).follow(life -> at.get());
			}
		}

		/** Estrellas que llegan de todas partes y se funden en la flecha. */
		private void gather(Minecraft client, RandomSource random) {
			for (int i = 0; i < 4; i++) {
				Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize()
						.scale(1.3 + random.nextDouble() * 0.6);
				float turn = 1.6F;
				follow(client, life -> hand.add(out.scale(Math.pow(1.0 - life, 0.8)).yRot(life * life * turn)),
						i == 0, i, random);
			}
		}

		/** Estrella de la carga que sigue ese recorrido y se encoge de golpe al llegar a la esfera. */
		private void follow(Minecraft client, MegaShapeParticle.Path to, boolean big, int color, RandomSource random) {
			MegaShapeParticle star = shape(client, big ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, to.at(0.0F),
					Vec3.ZERO, GALAXY_TICKS, 0.05F, colors.pick(color), colors.pick(color), MegaColors.WHITE);
			if (star != null) {
				star.shape(GALAXY_TICKS, big ? 0.15F : 0.045F + random.nextFloat() * 0.04F, 0.2F, 0.8F).follow(to);
			}
		}

		/** El puño o la mano golpea la esfera: onda de choque que se abre de cara al Pokémon. */
		private void shockwave(Minecraft client, RandomSource random) {
			Vec3 to = target(1.0F).subtract(hand).normalize();
			Vec3 side = to.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = side.cross(to);
			for (int wave = 0; wave < 2; wave++) {
				Vec3 center = hand.add(to.scale(0.15 + wave * 0.45));
				for (int i = 0; i < 28; i++) {
					double angle = Math.PI * 2.0 * i / 28.0;
					ringPiece(client, center, side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))),
							1.0 - wave * 0.4, 10, 0.075F, MegaColors.WHITE, colors.pick(i / 4));
				}
			}
			puffs(client, hand, 8, 0.2F, random);
			sparks(client, hand, 14, 0.2, 0.1F, random);
		}

		/** Brazos de estrellas que giran hacia la esfera, en un disco de cara a la cámara y por detrás del jugador. */
		private void galaxy(Minecraft client, RandomSource random) {
			Vec3 view = viewDirection(client, hand);
			Vec3 right = view.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = right.cross(view);
			for (int arm = 0; arm < GALAXY_ARMS; arm++) {
				for (int i = 0; i < 4; i++) {
					double start = Math.PI * 2.0 * arm / GALAXY_ARMS + (age + i * 0.25) * 0.16 + random.nextDouble() * 0.16;
					double radius = GALAXY_RADIUS * (0.75 + random.nextDouble() * 0.4);
					MegaShapeParticle.Path path = life -> {
						double left = Math.pow(1.0 - life, 0.8);
						double angle = start + life * life * GALAXY_TURN;
						return hand.add(right.scale(Math.cos(angle) * radius * left))
								.add(up.scale(Math.sin(angle) * radius * left)).add(view.scale(0.7 * left));
					};
					boolean big = i == 0 && random.nextBoolean();
					MegaShapeParticle star = shape(client, big ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH,
							path.at(0.0F), Vec3.ZERO, GALAXY_TICKS, big ? 0.16F : 0.05F + random.nextFloat() * 0.05F,
							arm == 3 ? TeraColors.rainbow(age / 4) : colors.pick(arm), colors.pick(arm), MegaColors.WHITE);
					// Grandes hasta llegar a la esfera: ahí se encogen de golpe.
					if (star != null) {
						star.shape(GALAXY_TICKS, big ? 0.16F : 0.05F + random.nextFloat() * 0.05F, 0.2F, 0.8F).follow(path);
					}
				}
			}
		}

		/** La esfera se enciende: destello, aro de luz de cara a la cámara y rayos cruzados. */
		private void flash(Minecraft client, RandomSource random) {
			puffs(client, hand, 10, 0.2F, random);
			Vec3 view = viewDirection(client, hand);
			Vec3 right = view.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = right.cross(view);
			int ring = 40;
			for (int i = 0; i < ring; i++) {
				double angle = Math.PI * 2.0 * i / ring;
				Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
				ringPiece(client, hand, out, 1.25, 13, 0.06F, MegaColors.WHITE, colors.pick(i / 5));
			}
			int rays = 6;
			for (int i = 0; i < rays; i++) {
				double angle = Math.PI * 2.0 * i / rays + 0.35;
				Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
				double length = i % 2 == 0 ? 2.1 : 1.4;
				for (int dot = 1; dot <= 12; dot++) {
					float along = dot / 12.0F;
					ringPiece(client, hand, out, length * along, 9, 0.075F * (1.0F - 0.75F * along), MegaColors.WHITE,
							colors.accent);
				}
			}
		}

		/** Pieza que sale del centro, frena a {@code distance} y se apaga. */
		private static void ringPiece(Minecraft client, Vec3 center, Vec3 out, double distance, int ticks, float size,
									  float[]... gradient) {
			MegaShapeParticle piece = shape(client, MegaParticles.MEGA_FLASH, center, Vec3.ZERO, ticks, size, gradient);
			if (piece != null) {
				piece.follow(life -> center.add(out.scale(distance * (1.0 - Math.pow(1.0 - Math.min(1.0, life), 3.0)))));
			}
		}

		private void trail(Minecraft client, RandomSource random) {
			for (int i = 0; i < 4; i++) {
				Vec3 at = flight(age + (digits == null ? 1 : -0.5F) - i * 0.25F, 1.0F);
				shape(client, MegaParticles.MEGA_FLASH, at, Vec3.ZERO, 9, 0.11F, MegaColors.WHITE, colors.accent, colors.main);
				shape(client, MegaParticles.MEGA_STAR, at.add(jitter(random, 0.3)), jitter(random, 0.05),
						12 + random.nextInt(6), 0.09F, MegaColors.WHITE, colors.pick(i));
			}
		}

		private void impact(Minecraft client, RandomSource random) {
			Vec3 center = target(1.0F);
			puffs(client, center, 12, 0.32F, random);
			sparks(client, center, 22, 0.26, 0.13F, random);
			if (digits != null) {
				digits.confetti(client, center, 24, 0.36, random);
			}
			groundRing(client, false);
		}

		/** Espera a que Mega Showdown ponga y quite su cristal. @return si hay que seguir esperando */
		private boolean waitForCrystal(Minecraft client, ClientLevel level, RandomSource random, boolean particles) {
			int since = age - path.hit();
			if (!(level.getEntity(pokemonEntityId) instanceof PokemonEntity pokemon) || since > CRYSTAL_TIMEOUT) {
				return false;
			}
			if (pokemon.getAspects().contains(CRYSTAL_ASPECT)) {
				if (++crystalTicks < CRYSTAL_TICKS) {
					return true;
				}
			} else if (crystalTicks == 0) {
				return since < CRYSTAL_START_TIMEOUT;
			}
			if (particles) {
				shatter(client, random);
			}
			return false;
		}

		/** El cristal se rompe: fragmentos en todas direcciones, estrellas y un anillo arcoíris. */
		private void shatter(Minecraft client, RandomSource random) {
			Vec3 center = target(1.0F);
			double scale = pokemon() instanceof PokemonEntity pokemon ? crystalScale(pokemon) : 1.0;
			for (int i = 0; i < 60; i++) {
				Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.7 + 0.35, random.nextGaussian()).normalize();
				// Salen de todo el alto del cristal, no solo del Pokémon.
				Vec3 at = feet().add(out.x * 1.4 * scale, random.nextDouble() * 5.0 * scale, out.z * 1.4 * scale);
				shape(client, MegaParticles.TERA_SHARD, at,
						out.scale(0.16 + random.nextDouble() * 0.24), 20 + random.nextInt(14),
						0.14F + random.nextFloat() * 0.2F, MegaColors.WHITE, colors.pick(i), colors.accent);
			}
			sparks(client, center, 16, 0.3, 0.12F, random);
			if (digits != null) {
				digits.confetti(client, center, 30, 0.45, random);
			}
			groundRing(client, true);
		}

		private void groundRing(Minecraft client, boolean rainbow) {
			Vec3 feet = feet();
			double radius = bodyRadius() + (rainbow ? 2.2 : 1.3);
			int pieces = 48;
			for (int i = 0; i < pieces; i++) {
				double angle = Math.PI * 2.0 * i / pieces;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				float[] color = rainbow ? TeraColors.rainbow(i / 8) : colors.pick(i / 4);
				ringPiece(client, feet.add(0.0, 0.15, 0.0), out, radius, rainbow ? 22 : 16, 0.09F, MegaColors.WHITE, color, color);
			}
		}

		private static void puffs(Minecraft client, Vec3 center, int count, float size, RandomSource random) {
			for (int i = 0; i < count; i++) {
				Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
				shape(client, MegaParticles.MEGA_FLASH, center.add(out.scale(size * 0.5)), out.scale(size * 0.4),
						6 + random.nextInt(3), size, MegaColors.WHITE, MegaColors.WHITE);
			}
		}

		private void sparks(Minecraft client, Vec3 center, int count, double speed, float size, RandomSource random) {
			for (int i = 0; i < count; i++) {
				Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
				shape(client, MegaParticles.MEGA_STAR, center, out.scale(speed * (0.6 + random.nextDouble() * 0.6)),
						12 + random.nextInt(8), size, MegaColors.WHITE, colors.pick(i), colors.main);
			}
		}

		private static MegaShapeParticle shape(Minecraft client, SimpleParticleType type, Vec3 at, Vec3 velocity,
											   int ticks, float size, float[]... gradient) {
			MegaShapeParticle particle = MegaShapeParticle.spawn(client, type, at, velocity);
			return particle == null ? null : particle.colors(gradient).shape(ticks, size, 0.15F, 0.45F);
		}

		/** Punto del arco en ese momento de la animación. */
		private Vec3 flight(float time, float partialTick) {
			double along = Math.clamp((time - path.release()) / (path.hit() - path.release()), 0.0, 1.0);
			return from.lerp(target(partialTick), along).add(0.0, Math.sin(along * Math.PI) * (path.strike() ? 0.0 : ARC_HEIGHT), 0.0);
		}

		/** Centro del Pokémon, o un punto delante del jugador si no hay. */
		private Vec3 target(float partialTick) {
			Entity pokemon = pokemon();
			return pokemon == null ? fallbackTarget
					: pokemon.getPosition(partialTick).add(0.0, pokemon.getBbHeight() * 0.55, 0.0);
		}

		private Vec3 feet() {
			Entity pokemon = pokemon();
			return pokemon == null ? fallbackTarget.add(0.0, -0.8, 0.0) : pokemon.position();
		}

		private double bodyRadius() {
			Entity pokemon = pokemon();
			return pokemon == null ? 0.5 : Math.clamp(pokemon.getBbWidth() * 0.5, 0.4, 2.5);
		}

		private Entity pokemon() {
			ClientLevel level = Minecraft.getInstance().level;
			return level == null || pokemonEntityId < 0 ? null : level.getEntity(pokemonEntityId);
		}

		/** Horizontal, de la cámara hacia el punto: los discos se dibujan de cara a quien mira. */
		private static Vec3 viewDirection(Minecraft client, Vec3 at) {
			Vec3 to = at.subtract(client.gameRenderer.getMainCamera().getPosition());
			Vec3 flat = new Vec3(to.x, 0.0, to.z);
			return flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
		}

		private static Vec3 jitter(RandomSource random, double size) {
			return new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).scale(size);
		}
	}
}
