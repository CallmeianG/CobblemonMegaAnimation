package io.github.callmeiang.megaanim.client.effects;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import io.github.callmeiang.megaanim.client.AnimationGroups;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.OmniDial;
import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Poké Ball y efectos del Dinamax, en cada cliente que ve la animación.
 *
 * <ol>
 *   <li><b>Retirar:</b> un haz rojo lleva al Pokémon a su Poké Ball. Solo deja de dibujarse ({@link #hides}).</li>
 *   <li><b>Carga:</b> la Maximuñequera, en el mismo brazo, suelta rayos y energía que pasan a la bola.</li>
 *   <li><b>Crece:</b> destello, y la bola se vuelve gigante bajo una capa de energía rosa.</li>
 *   <li><b>Lanzamiento:</b> sale como diga la animación ({@link DynamaxRoutine}) hasta el sitio del Pokémon.</li>
 *   <li><b>Aparición:</b> explosión y tormenta mientras crece ({@link DynamaxGrowth}).</li>
 * </ol>
 * Con las partículas desactivadas en los ajustes solo se ve la bola.
 */
public final class DynamaxEffects {

	/** El modelo de las Poké Ball de Cobblemon: ancho y centro, en bloques. */
	private static final float MODEL_SIZE = 8.5F / 16.0F;
	private static final float MODEL_CENTER_Y = 0.25F;
	/** Escala a la que Mega Showdown lleva al Pokémon, por defecto; aquí solo sirve para encuadrarlo. */
	private static final double GIANT_SCALE = 4.0;
	/** Alto mínimo que encuadra la cámara, en bloques, para no pegarse a los Pokémon pequeños. */
	private static final double MIN_CAMERA_HEIGHT = 3.5;
	/** Lo que sigue la cámara al Pokémon desde que aparece: crecer (3 s) y un momento para verlo. */
	private static final int CAMERA_AFTER_HIT = 90;

	private static final Map<UUID, Scene> SCENES = new HashMap<>();

	private DynamaxEffects() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(DynamaxEffects::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SCENES.clear());
		WorldRenderEvents.AFTER_ENTITIES.register(DynamaxEffects::render);
	}

	/** Empieza los efectos de la animación que el jugador acaba de empezar. */
	public static void started(AbstractClientPlayer player, ResourceLocation ball, int pokemonEntityId) {
		DynamaxRoutine routine = DynamaxRoutine.of(AnimationPlayer.currentAnimation(player));
		if (routine == null) {
			return;
		}
		Scene previous = SCENES.put(player.getUUID(), new Scene(player.getUUID(), routine,
				new ItemStack(BuiltInRegistries.ITEM.get(ball)), pokemonEntityId));
		if (previous != null) {
			previous.dropDigits();
		}
		if (player == Minecraft.getInstance().player
				&& player.clientLevel.getEntity(pokemonEntityId) instanceof PokemonEntity pokemon) {
			double growth = GIANT_SCALE / pokemon.getPokemon().getScaleModifier();
			CinematicCamera.followGiant(pokemon, Math.max(MIN_CAMERA_HEIGHT, pokemon.getBbHeight() * growth),
					pokemon.getBbWidth() * growth, routine.cameraLeavesAt(), routine.hit() + CAMERA_AFTER_HIT);
		}
	}

	/** @return si esa entidad está ahora dentro de una Poké Ball y no debe dibujarse */
	public static boolean hides(Entity entity) {
		if (SCENES.isEmpty()) {
			return false;
		}
		for (Scene scene : SCENES.values()) {
			if (scene.pokemonEntityId == entity.getId() && scene.age >= scene.routine.recalled()
					&& scene.age < scene.routine.hit()) {
				return true;
			}
		}
		return false;
	}

	private static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) {
			SCENES.clear();
			return;
		}
		if (!client.isPaused()) {
			// Si se corta la animación, la escena desaparece y el Pokémon vuelve a verse.
			SCENES.entrySet().removeIf(entry -> {
				boolean running = level.getPlayerByUUID(entry.getKey()) instanceof AbstractClientPlayer player
						&& entry.getValue().tick(client, player);
				if (!running) {
					entry.getValue().dropDigits();
				}
				return !running;
			});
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
			if (!scene.bolts.isEmpty()) {
				scene.bolts.render(matrices, context.consumers().getBuffer(RenderType.debugQuads()), camera, partialTick);
			}
			float time = scene.age + partialTick;
			Vec3 at = scene.ballPosition(context.world(), time, partialTick);
			if (at == null) {
				continue;
			}
			DynamaxRoutine routine = scene.routine;
			float size = routine.size(time);
			matrices.pushPose();
			matrices.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
			// El botón mira siempre hacia donde está de cara el jugador; en el aire, la bola gira.
			matrices.mulPose(Axis.YP.rotationDegrees(-scene.facing(context.world(), partialTick) - routine.twirled(time)));
			if (time > routine.release()) {
				// Con efecto, gira de lado.
				Axis axis = routine.flight().curve() == 0.0 ? Axis.XP : Axis.YP;
				matrices.mulPose(axis.rotationDegrees((time - routine.release()) * 24.0F));
			}
			matrices.scale(size, size, size);
			matrices.pushPose();
			matrices.scale(1.0F / MODEL_SIZE, 1.0F / MODEL_SIZE, 1.0F / MODEL_SIZE);
			matrices.translate(0.5F, 0.5F - MODEL_CENTER_Y, 0.5F);
			Minecraft.getInstance().getItemRenderer().renderStatic(scene.ball, ItemDisplayContext.NONE,
					LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, matrices, context.consumers(), context.world(), 0);
			matrices.popPose();
			float energy = Mth.clamp((time - routine.charge()) / (routine.flash() - routine.charge()), 0.0F, 1.0F);
			if (energy > 0.0F) {
				// La bola tiene que quedar dibujada antes: si no, la capa, aunque transparente, la taparía.
				if (context.consumers() instanceof MultiBufferSource.BufferSource buffers) {
					buffers.endBatch();
				}
				shell(matrices.last().pose(), context.consumers().getBuffer(RenderType.debugQuads()), energy, (int) time / 2);
			}
			matrices.popPose();
		}
	}

	/** Capa de energía: cada cara del cubo, en celdas rosas que parpadean. */
	private static void shell(Matrix4f pose, VertexConsumer buffer, float energy, int beat) {
		int cells = 5;
		float half = 0.53F;
		float step = 2.0F * half / cells;
		for (int face = 0; face < 6; face++) {
			for (int u = 0; u < cells; u++) {
				for (int v = 0; v < cells; v++) {
					int hash = (face * 73 + u * 31 + v * 17 + beat / 2 * 7) * 2654435 >>> 7;
					float light = (hash & 7) / 7.0F;
					float[] color = light > 0.5F ? DynamaxParticles.PINK : DynamaxParticles.MAGENTA;
					// Transparente: debajo tiene que reconocerse la Poké Ball.
					float alpha = energy * (0.16F + 0.26F * light);
					float gap = step * 0.05F;
					float u0 = -half + u * step + gap;
					float v0 = -half + v * step + gap;
					float u1 = u0 + step - 2.0F * gap;
					float v1 = v0 + step - 2.0F * gap;
					corner(pose, buffer, face, half, u0, v0, color, alpha);
					corner(pose, buffer, face, half, u1, v0, color, alpha);
					corner(pose, buffer, face, half, u1, v1, color, alpha);
					corner(pose, buffer, face, half, u0, v1, color, alpha);
				}
			}
		}
	}

	private static void corner(Matrix4f pose, VertexConsumer buffer, int face, float half, float u, float v, float[] color,
							   float alpha) {
		float d = face % 2 == 0 ? half : -half;
		float x = face < 2 ? d : u;
		float y = face < 2 ? u : face < 4 ? d : v;
		float z = face < 4 ? v : d;
		buffer.addVertex(pose, x, y, z).setColor(color[0], color[1], color[2], alpha);
	}

	/** Un Dinamax en marcha. */
	private static final class Scene {
		private final UUID playerId;
		private final DynamaxRoutine routine;
		private final ItemStack ball;
		private final int pokemonEntityId;
		private final EnergyBolts bolts = new EnergyBolts();
		private DynamaxGrowth growth;
		private int age;
		/** Centro de la bola en este tick. */
		private Vec3 center;
		/** Salida del lanzamiento (nula hasta entonces) y destino si no hay Pokémon. */
		private Vec3 from;
		private Vec3 fallbackTarget;
		/** Números de la broma del 67, o {@code null} en las demás. */
		private final GiantSixSeven digits;

		private Scene(UUID playerId, DynamaxRoutine routine, ItemStack ball, int pokemonEntityId) {
			this.playerId = playerId;
			this.routine = routine;
			this.ball = ball;
			this.pokemonEntityId = pokemonEntityId;
			this.digits = routine.joke() ? new GiantSixSeven(DynamaxParticles.PINK, MegaColors.GOLD, routine.digits(), routine.flash(),
					routine.release(), routine.hit()) : null;
		}

		/** @return si sigue en marcha */
		private boolean tick(Minecraft client, AbstractClientPlayer player) {
			age++;
			bolts.tick();
			RandomSource random = player.getRandom();
			boolean particles = ClientSettings.particlesEnabled(AnimationGroups.of(playerId));
			if (age <= routine.release()) {
				if (!routine.animation().equals(AnimationPlayer.currentAnimation(player))) {
					return false;
				}
				if (particles) {
					dial(client, player, random);
				}
				if (age < routine.grab()) {
					return true; // aún no tiene la bola
				}
				center = held(player, age, 1.0F);
				if (center == null) {
					return false;
				}
				fallbackTarget = player.position().add(Vec3.directionFromRotation(0.0F, player.yBodyRot).scale(5.0))
						.add(0.0, 0.8, 0.0);
				if (age == routine.release()) {
					from = center;
				}
				if (particles) {
					inHand(client, player, random);
				}
				if (digits != null && age >= routine.digits()) {
					if (age == routine.digits() && particles) {
						DynamaxParticles.burst(client, center, 26, 1.4, 0.12F, random);
						DynamaxParticles.ringToCamera(client, center, 1.6, 40, 10, 0.08F);
					}
					digits.held(client, age, center, joint(player, ActivatorAnchor.ORB_RIGHT_HAND, age, 1.0F),
							joint(player, ActivatorAnchor.ORB_LEFT_HAND, age, 1.0F), particles, random);
				}
				return true;
			}
			if (age < routine.hit()) {
				if (digits != null) {
					digits.thrown(client, age, flight(age, 1.0F));
				}
				if (particles) {
					gateBursts(client);
					trail(client, random);
				}
				return true;
			}
			if (!particles) {
				return false;
			}
			Entity pokemon = pokemon();
			if (growth == null) {
				growth = new DynamaxGrowth(bolts, fallbackTarget.subtract(0.0, 0.8, 0.0));
			} else if (pokemon == null && pokemonEntityId >= 0) {
				return false; // se debilitó o salió del combate
			}
			if (digits != null) {
				digits.crown(client, age, target(1.0F), pokemon == null ? fallbackTarget.subtract(0.0, 0.8, 0.0) : pokemon.position(),
						pokemon == null ? 1.6 : pokemon.getBbHeight(), random);
			}
			return growth.tick(client, player.clientLevel, pokemon, random);
		}

		private void dropDigits() {
			if (digits != null) {
				digits.drop();
			}
		}

		private void inHand(Minecraft client, AbstractClientPlayer player, RandomSource random) {
			if (age == routine.recall()) {
				Entity pokemon = pokemon();
				if (pokemon != null) {
					bolts.beam(() -> center, () -> pokemon.position().add(0.0, pokemon.getBbHeight() * 0.5, 0.0), 0.16F,
							routine.recalled() - routine.recall() + 2, DynamaxParticles.RED);
				}
			}
			if (age >= routine.recall() && age < routine.recalled()) {
				recall(client, random);
			}
			if (age == routine.recalled() + 1) {
				DynamaxParticles.burst(client, center, 10, 0.5, 0.07F, random);
			}
			if (age >= routine.charge() && age < routine.flash()) {
				charge(client, player, random);
			}
			if (age == routine.flash()) {
				DynamaxParticles.burst(client, center, 30, 2.4, 0.2F, random);
				DynamaxParticles.ringToCamera(client, center, 2.6, 48, 13, 0.11F);
				DynamaxParticles.groundWave(client, player.clientLevel, player.position(), 2.4, 18, random);
			}
			if (age > routine.flash() + 3) {
				giant(client, random);
			}
			if (!routine.gates().isEmpty() && age > routine.charge()) {
				halo(client);
			}
			int gate = routine.gates().indexOf(age);
			if (gate >= 0) {
				openGate(client, gate, random);
			}
			if (routine.bouncesAt(age)) {
				DynamaxParticles.groundWave(client, player.clientLevel, center.subtract(0.0, DynamaxRoutine.GIANT * 0.5, 0.0), 1.8, 16, random);
			}
			if (age == routine.release()) {
				if (routine.flight().struck()) {
					// El golpe: la bola estalla en chispas y salen dos ondas más.
					DynamaxParticles.burst(client, center, 26, 2.2, 0.17F, random);
					DynamaxParticles.ringToCamera(client, center, 3.0, 56, 13, 0.13F);
				}
				// Empujón hacia arriba y tierra que salta bajo los pies.
				DynamaxParticles.groundWave(client, player.clientLevel, player.position(), 2.0, 26, random);
				DynamaxParticles.ringToCamera(client, center, 1.8, 40, 11, 0.1F);
			}
		}

		/** Chispas de la ruleta del Omniaro; el último clic es el que elige el Dinamax. */
		private void dial(Minecraft client, AbstractClientPlayer player, RandomSource random) {
			int[] clicks = OmniDial.clicks(routine.animation());
			for (int i = 0; i < clicks.length; i++) {
				Vec3 wrist = age == clicks[i] ? joint(player, ActivatorAnchor.RIGHT_WRIST, age, 1.0F) : null;
				if (wrist != null) {
					boolean chosen = i == clicks.length - 1;
					OmniDialEffect.click(client, wrist, chosen, random);
					if (chosen) {
						DynamaxParticles.burst(client, wrist, 16, 0.8, 0.07F, random);
					}
				}
			}
		}

		/** El Omniaro sostiene la bola: dos aros inclinados que giran a su alrededor, como los de un planeta. */
		private void halo(Minecraft client) {
			double radius = routine.size(age) * 0.95 + 0.12;
			for (int i = 0; i < 8; i++) {
				double start = age * 0.22 + Math.PI * 2.0 * i / 8.0;
				double tilt = i % 2 == 0 ? 0.45 : -0.45;
				DynamaxParticles.shape(client, i < 2 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 7, i < 2 ? 0.1F : 0.06F, life -> {
					double angle = start + life * 1.6;
					double x = Math.cos(angle) * radius;
					return center.add(x, x * tilt, Math.sin(angle) * radius);
				}, MegaColors.WHITE, DynamaxParticles.pick(i / 2), DynamaxParticles.MAGENTA);
			}
		}

		/** Centro del anillo número {@code index}, entre la bola y su destino. */
		private Vec3 gateCenter(Vec3 start, int index) {
			return start.lerp(target(1.0F), gateProgress(index));
		}

		private double gateProgress(int index) {
			return 0.3 + 0.5 * index / Math.max(1, routine.gates().size() - 1);
		}

		/** Se abre un anillo de luz de cara al Pokémon, que gira hasta que la bola lo cruza. Cada uno es mayor. */
		private void openGate(Minecraft client, int index, RandomSource random) {
			Vec3 at = gateCenter(center, index);
			Vec3 forward = target(1.0F).subtract(center).normalize();
			Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = right.cross(forward);
			double radius = 0.95 + index * 0.25;
			int crossed = routine.release() + (int) Math.ceil(gateProgress(index) * (routine.hit() - routine.release()));
			int ticks = crossed - age;
			for (int i = 0; i < 48; i++) {
				double start = Math.PI * 2.0 * i / 48.0;
				boolean mark = i % 12 == 0; // cuatro marcas, como los símbolos del Omniaro
				double turn = index % 2 == 0 ? 1.8 : -1.8;
				DynamaxParticles.shape(client, mark ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, ticks, mark ? 0.24F : 0.09F, life -> {
					double angle = start + life * turn;
					double open = radius * Math.min(1.0, life * ticks / 4.0);
					return at.add(right.scale(Math.cos(angle) * open)).add(up.scale(Math.sin(angle) * open));
				}, MegaColors.WHITE, mark ? MegaColors.GOLD : DynamaxParticles.pick(index), DynamaxParticles.pick(index));
			}
			for (int i = 0; i < 4; i++) {
				double angle = Math.PI * 0.5 * i;
				Vec3 a = at.add(right.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
				Vec3 b = at.add(right.scale(Math.cos(angle + 1.5) * radius)).add(up.scale(Math.sin(angle + 1.5) * radius));
				bolts.bolt(() -> a, () -> b, 0.05F, 7, DynamaxParticles.pick(i), random);
			}
		}

		/** Al cruzar cada anillo, estalla hacia fuera. */
		private void gateBursts(Minecraft client) {
			for (int i = 0; i < routine.gates().size(); i++) {
				if (age == routine.release() + (int) Math.ceil(gateProgress(i) * (routine.hit() - routine.release()))) {
					Vec3 forward = target(1.0F).subtract(from).normalize();
					Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
					DynamaxParticles.ring(client, gateCenter(from, i), right, right.cross(forward), 2.0 + i * 0.5, 44, 11, 0.15F);
				}
			}
		}

		/** Se deshace en luz roja que entra en la bola. */
		private void recall(Minecraft client, RandomSource random) {
			Entity pokemon = pokemon();
			if (pokemon == null) {
				return;
			}
			Vec3 body = pokemon.position().add(0.0, pokemon.getBbHeight() * 0.5, 0.0);
			for (int i = 0; i < 16; i++) {
				Vec3 start = body.add(DynamaxParticles.direction(random).multiply(pokemon.getBbWidth() * 0.6,
						pokemon.getBbHeight() * 0.5, pokemon.getBbWidth() * 0.6));
				DynamaxParticles.shape(client, MegaParticles.MEGA_FLASH, 8 + random.nextInt(3), 0.12F,
						life -> start.lerp(center, life * life), MegaColors.WHITE, DynamaxParticles.RED, DynamaxParticles.RED);
			}
		}

		/** Cada vez más rápido: energía que llega de todas partes, rayos de la muñequera a la bola y aros que se cierran. */
		private void charge(Minecraft client, AbstractClientPlayer player, RandomSource random) {
			Supplier<Vec3> wrist = () -> {
				Vec3 at = joint(player, ActivatorAnchor.RIGHT_WRIST, Math.min(age, routine.flash()), 1.0F);
				return at == null ? center : at;
			};
			float energy = (float) (age - routine.charge()) / (routine.flash() - routine.charge());
			for (int i = 0; i < 3 + (int) (energy * 4.0F); i++) {
				Vec3 out = DynamaxParticles.direction(random).scale(1.0 + random.nextDouble() * 0.9);
				DynamaxParticles.shape(client, i == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 11,
						i == 0 ? 0.13F : 0.06F, life -> center.add(out.yRot(life * 2.0F).scale(Math.pow(1.0 - life, 0.8))),
						DynamaxParticles.pick(i), DynamaxParticles.PINK, MegaColors.WHITE);
			}
			if (age % 2 == 0) {
				Vec3 out = DynamaxParticles.direction(random).scale(0.5 + energy * 0.9);
				bolts.bolt(wrist, () -> center.add(out), 0.035F + 0.03F * energy, 4, DynamaxParticles.pick(age / 2), random);
			}
			if (age % 6 == 1) {
				closingRing(client);
			}
		}

		private void closingRing(Minecraft client) {
			Vec3 view = center.subtract(client.gameRenderer.getMainCamera().getPosition());
			Vec3 right = view.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = right.cross(view).normalize();
			for (int i = 0; i < 32; i++) {
				double angle = Math.PI * 2.0 * i / 32.0;
				Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
				DynamaxParticles.shape(client, MegaParticles.MEGA_FLASH, 9, 0.05F,
						life -> center.add(out.scale(1.5 * (1.0 - life))), DynamaxParticles.MAGENTA, DynamaxParticles.PINK,
						MegaColors.WHITE);
			}
		}

		/** La bola gigante rebosa: humo de energía que se le escapa y chispazos por su superficie. */
		private void giant(Minecraft client, RandomSource random) {
			for (int i = 0; i < 2; i++) {
				Vec3 out = DynamaxParticles.direction(random).scale(DynamaxRoutine.GIANT * 0.72);
				DynamaxParticles.shape(client, MegaParticles.MEGA_FLASH, 14, 0.08F,
						life -> center.add(out.scale(1.0 + life * 0.45)).add(0.0, life * 0.6, 0.0),
						DynamaxParticles.PINK, DynamaxParticles.MAGENTA, DynamaxParticles.DARK);
			}
			if (age % 4 == 0) {
				Vec3 a = DynamaxParticles.direction(random).scale(DynamaxRoutine.GIANT * 0.8);
				Vec3 b = a.add(DynamaxParticles.direction(random).scale(DynamaxRoutine.GIANT * 0.7)).normalize().scale(DynamaxRoutine.GIANT * 0.95);
				bolts.bolt(() -> center.add(a), () -> center.add(b), 0.045F, 5, DynamaxParticles.pick(age / 4), random);
			}
		}

		/** Estela de cometa con dos hélices alrededor. */
		private void trail(Minecraft client, RandomSource random) {
			for (int i = 0; i < 4; i++) {
				float time = age - i / 4.0F;
				Vec3 at = flight(time, 1.0F);
				Vec3 loose = at.add(DynamaxParticles.direction(random).scale(DynamaxRoutine.GIANT * 0.35));
				DynamaxParticles.shape(client, MegaParticles.MEGA_FLASH, 13, 0.26F, life -> loose, MegaColors.WHITE,
						DynamaxParticles.PINK, DynamaxParticles.DARK);
				for (int strand = 0; strand < 2; strand++) {
					double angle = time * 1.1 + Math.PI * strand;
					Vec3 around = at.add(Math.cos(angle) * DynamaxRoutine.GIANT * 0.8, Math.sin(angle) * DynamaxRoutine.GIANT * 0.8, 0.0);
					DynamaxParticles.shape(client, i == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 11,
							i == 0 ? 0.18F : 0.08F, life -> around, MegaColors.WHITE, DynamaxParticles.RED, DynamaxParticles.MAGENTA);
				}
			}
		}

		/** Dónde se dibuja la bola, o {@code null} si aún no la ha cogido o ya llegó. */
		private Vec3 ballPosition(ClientLevel level, float time, float partialTick) {
			if (time < routine.grab() || time >= routine.hit() || routine.joke() && time >= routine.digits()) {
				return null;
			}
			if (from != null) {
				return flight(time, partialTick);
			}
			return level.getPlayerByUUID(playerId) instanceof AbstractClientPlayer player ? held(player, time, partialTick) : null;
		}

		/** Hacia dónde mira el cuerpo, contando la media vuelta de la animación. */
		private float facing(ClientLevel level, float partialTick) {
			if (!(level.getPlayerByUUID(playerId) instanceof AbstractClientPlayer player)) {
				return 0.0F;
			}
			// En el aire conserva el giro con el que salió.
			return Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot)
					+ AnimationPlayer.bodyTurnAt(routine.animation(), Math.min(age + partialTick, routine.release()));
		}

		private Vec3 held(AbstractClientPlayer player, float time, float partialTick) {
			Vec3 at = routine.position(time);
			return at == null ? null : MegaKeyMomentEffects.worldPosition(player, at, partialTick);
		}

		private Vec3 joint(AbstractClientPlayer player, ActivatorAnchor anchor, float time, float partialTick) {
			Vec3 relative = AnimationPlayer.anchorPositionAt(routine.animation(), time, anchor);
			return relative == null ? null : MegaKeyMomentEffects.worldPosition(player, relative, partialTick);
		}

		private Vec3 flight(float time, float partialTick) {
			double along = Mth.clamp((time - routine.release()) / (routine.hit() - routine.release()), 0.0F, 1.0F);
			Vec3 target = target(partialTick);
			Vec3 right = target.subtract(from).multiply(1.0, 0.0, 1.0).normalize().yRot(-Mth.HALF_PI);
			double bulge = Math.sin(along * Math.PI);
			return from.lerp(target, along).add(0.0, bulge * routine.flight().arc(), 0.0)
					.add(right.scale(bulge * routine.flight().curve()));
		}

		private Vec3 target(float partialTick) {
			Entity pokemon = pokemon();
			return pokemon == null ? fallbackTarget
					: pokemon.getPosition(partialTick).add(0.0, pokemon.getBbHeight() * 0.5, 0.0);
		}

		private Entity pokemon() {
			ClientLevel level = Minecraft.getInstance().level;
			return level == null || pokemonEntityId < 0 ? null : level.getEntity(pokemonEntityId);
		}
	}
}
