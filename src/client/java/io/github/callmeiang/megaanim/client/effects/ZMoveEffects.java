package io.github.callmeiang.megaanim.client.effects;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Efectos de los movimientos Z, en cada cliente que ve la animación. El oro es común a todos y el segundo color es el del
 * tipo del cristal ({@link TeraColors}).
 *
 * <ol>
 *   <li><b>Destello:</b> el activador brilla con las muñecas cruzadas.</li>
 *   <li><b>Aura:</b> crece desde el suelo mientras el jugador baila y llega arriba en la pose final.</li>
 *   <li><b>Lanzamiento:</b> sale en cintas ({@link ZRibbons}) hacia el Pokémon.</li>
 *   <li><b>Impacto:</b> entran en él y lo envuelven; después Mega Showdown pone su aura.</li>
 * </ol>
 * Con las partículas desactivadas en los ajustes solo se ven las cintas (y los números de la broma).
 */
public final class ZMoveEffects {

	/** Lo que tardan las colas de las cintas en entrar en el Pokémon. */
	private static final int TAIL_TICKS = 9;
	/** Energía alrededor del Pokémon tras el impacto. */
	private static final int AURA_TICKS = 40;
	/** Lo que se queda la cámara tras el impacto: el aura de Mega Showdown y el principio del ataque. */
	private static final int CAMERA_AFTER_HIT = 70;
	/** Empieza a alejarse un poco antes del lanzamiento, para no quedar en medio. */
	private static final int CAMERA_BEFORE_RELEASE = 6;
	/** Alto del Pokémon que cabe con tamaño 1 ({@link CinematicCamera#followPokemon}), en bloques. */
	private static final double CAMERA_HEIGHT = 5.0;
	/** Tamaño de los efectos de la broma. */
	private static final double JOKE_SIZE = 1.2;
	/** Lo que esperan la cámara y el jugador, tras el impacto, para volver con el gesto del cristal. */
	private static final int CAMERA_BACK = 6;

	private static final int FLASH_TICKS = 12;
	/** Luz del activador y del impacto. */
	private static final float[] SKY = {0.45F, 0.75F, 1.0F};
	private static final float[] BLUSH = {1.0F, 0.72F, 0.86F};

	private static final Map<UUID, Scene> SCENES = new HashMap<>();

	private ZMoveEffects() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ZMoveEffects::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SCENES.clear());
		WorldRenderEvents.AFTER_ENTITIES.register(ZMoveEffects::render);
	}

	/** Empieza los efectos de la animación que el jugador acaba de empezar. */
	public static void started(AbstractClientPlayer player, String crystalType, int pokemonEntityId) {
		ZMoveRoutine routine = ZMoveRoutine.of(AnimationPlayer.currentAnimation(player));
		if (routine == null) {
			return;
		}
		Scene previous = SCENES.put(player.getUUID(), new Scene(player, routine, TeraColors.of(crystalType), pokemonEntityId));
		if (previous != null) {
			previous.drop();
		}
		if (player == Minecraft.getInstance().player) {
			CinematicCamera.keepInFront();
			if (player.clientLevel.getEntity(pokemonEntityId) instanceof PokemonEntity pokemon) {
				CinematicCamera.followPokemon(pokemon, Math.clamp(pokemon.getBbHeight() / CAMERA_HEIGHT, 0.55, 2.5),
						routine.release() - CAMERA_BEFORE_RELEASE, routine.hit() + CAMERA_AFTER_HIT);
				if (routine.gesture()) {
					CinematicCamera.comeBack(routine.hit() + CAMERA_BACK);
				}
			}
		}
	}

	private static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) {
			SCENES.clear();
			return;
		}
		if (!client.isPaused()) {
			SCENES.entrySet().removeIf(entry -> {
				boolean running = level.getPlayerByUUID(entry.getKey()) instanceof AbstractClientPlayer player
						&& entry.getValue().tick(client, player);
				if (!running) {
					entry.getValue().drop();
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
			scene.renderRibbons(context, matrices, camera, partialTick);
		}
	}

	/** Un movimiento Z en marcha. */
	private static final class Scene {
		private final UUID playerId;
		private final ZMoveRoutine routine;
		private final TeraColors colors;
		private final int pokemonEntityId;
		private final EnergyBolts bolts = new EnergyBolts();
		/** Números de la broma del 67, o {@code null} en las demás. */
		private final GiantSixSeven digits;
		private int age;
		private final ZRibbons ribbons;
		/** Salida del lanzamiento (nula hasta entonces) y destino si no hay Pokémon. */
		private Vec3 from;
		private Vec3 fallbackTarget;

		private Scene(AbstractClientPlayer player, ZMoveRoutine routine, TeraColors colors, int pokemonEntityId) {
			this.playerId = player.getUUID();
			this.routine = routine;
			this.colors = colors;
			this.pokemonEntityId = pokemonEntityId;
			this.ribbons = new ZRibbons(player.getRandom());
			this.digits = routine.joke() ? new GiantSixSeven(colors.main, MegaColors.GOLD, routine.digits(), routine.full(),
					routine.release(), routine.hit()) : null;
			aim(player);
		}

		private void aim(AbstractClientPlayer player) {
			fallbackTarget = player.position().add(Vec3.directionFromRotation(0.0F, player.yBodyRot).scale(5.0)).add(0.0, 0.8, 0.0);
		}

		private void drop() {
			if (digits != null) {
				digits.drop();
			}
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
				aim(player);
				if (age == routine.release()) {
					from = chest(player);
				}
				if (particles) {
					flash(client, player, random);
					aura(client, player, random);
				}
				return digits == null || holdDigits(client, player, particles, random);
			}
			if (age < routine.hit()) {
				if (digits != null) {
					digits.thrown(client, age, flight(age, 1.0F));
				}
				if (particles) {
					trail(client, random);
				}
				return true;
			}
			return impact(client, player, particles, random);
		}

		// ---- Destello y aura del jugador

		/** El oro de los movimientos Z con el color del tipo. */
		private float[] gold(int i) {
			return i % 3 == 0 ? colors.pick(i / 3) : MegaColors.GOLD;
		}

		private void flash(Minecraft client, AbstractClientPlayer player, RandomSource random) {
			int[] clicks = OmniDial.clicks(routine.animation());
			for (int i = 0; i < clicks.length; i++) {
				Vec3 at = age == clicks[i] ? joint(player, routine.wrist(), age, 1.0F) : null;
				if (at != null) {
					OmniDialEffect.click(client, at, i == clicks.length - 1, random);
				}
			}
			int since = age - routine.flash();
			Vec3 wrist = since >= -4 && since < FLASH_TICKS ? joint(player, routine.wrist(), age, 1.0F) : null;
			if (wrist == null) {
				return;
			}
			if (since == 0) {
				DynamaxParticles.burst(client, wrist, 18, 0.9, 0.08F, random, i -> MegaColors.WHITE, colors.main);
				DynamaxParticles.ringToCamera(client, wrist, 1.1, 36, 11, 0.07F, i -> SKY, SKY);
			}
			if (since < 0) {
				for (int i = 0; i < 4; i++) {
					Vec3 out = DynamaxParticles.direction(random).scale(0.8 + random.nextDouble() * 0.6);
					DynamaxParticles.shape(client, MegaParticles.MEGA_FLASH, 6, 0.05F, life -> wrist.add(out.scale(1.0 - life)), SKY, MegaColors.WHITE);
				}
			} else if (since % 2 == 0) {
				// Rayos de luz que giran despacio, de cara a la cámara.
				Vec3 view = wrist.subtract(client.gameRenderer.getMainCamera().getPosition()).normalize();
				Vec3 right = SixSevenDigits.cameraRight(client);
				Vec3 up = right.cross(view);
				for (int i = 0; i < 6; i++) {
					double angle = Math.PI * i / 3.0 + since * 0.06;
					Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(i % 2 == 0 ? 1.0 : 0.6);
					bolts.beam(() -> wrist, () -> wrist.add(out), 0.05F, 3, SKY);
				}
			}
		}

		/** Llamas doradas alrededor del jugador, cada vez más altas. */
		private void aura(Minecraft client, AbstractClientPlayer player, RandomSource random) {
			if (digits != null || age < routine.aura()) {
				if (digits != null && age == routine.full()) {
					Vec3 at = chest(player).add(0.0, 1.0, 0.0);
					DynamaxParticles.burst(client, at, 26, 1.8, 0.14F, random, this::gold, colors.main);
					DynamaxParticles.ringToCamera(client, at, 2.0, 44, 12, 0.09F, this::gold, colors.main);
				}
				return;
			}
			Vec3 feet = player.position();
			float grown = Mth.clamp((float) (age - routine.aura()) / (routine.full() - routine.aura()), 0.0F, 1.0F);
			if (age == routine.aura() || age == routine.full()) {
				boolean full = age == routine.full();
				DynamaxParticles.groundWave(client, player.clientLevel, feet, full ? 2.4 : 1.2, full ? 20 : 6, random, this::gold, colors.main);
				if (full) {
					DynamaxParticles.ringToCamera(client, chest(player), 2.0, 48, 12, 0.1F, this::gold, colors.main);
				}
			}
			Vec3 toCamera = client.gameRenderer.getMainCamera().getPosition().subtract(feet).multiply(1.0, 0.0, 1.0).normalize();
			int flames = 4 + (int) (grown * 7.0F);
			for (int i = 0; i < flames; i++) {
				double angle = random.nextDouble() * Math.PI * 2.0;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				// Delante del jugador, más pequeñas y bajas: que se le vea bailar.
				boolean before = out.dot(toCamera) > 0.15;
				double radius = 0.65 + random.nextDouble() * 0.25;
				double height = (before ? 0.5 : 0.8 + random.nextDouble() * 1.7) * (0.35 + 0.65 * grown);
				double wave = random.nextDouble() * Math.PI * 2.0;
				DynamaxParticles.shape(client, i % 5 == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 11 + random.nextInt(5),
						before ? 0.07F : 0.13F + 0.09F * grown, life -> {
							double in = radius * (1.0 - life * 0.45) + Math.sin(wave + life * 6.0) * 0.07;
							return feet.add(out.x * in, 0.05 + life * height, out.z * in);
						}, MegaColors.WHITE, gold(i + 1), i % 2 == 0 ? MegaColors.GOLD : colors.main);
			}
			if (age == routine.release()) {
				Vec3 at = chest(player);
				DynamaxParticles.ringToCamera(client, at, 2.8, 56, 12, 0.12F, this::gold, colors.main);
				DynamaxParticles.burst(client, at, 34, 2.4, 0.14F, random, this::gold, colors.main);
				DynamaxParticles.groundWave(client, player.clientLevel, feet, 2.6, 24, random, this::gold, colors.main);
			}
		}

		private boolean holdDigits(Minecraft client, AbstractClientPlayer player, boolean particles, RandomSource random) {
			if (age < routine.digits()) {
				return true;
			}
			Vec3 right = joint(player, ActivatorAnchor.ORB_RIGHT_HAND, age, 1.0F);
			Vec3 left = joint(player, ActivatorAnchor.ORB_LEFT_HAND, age, 1.0F);
			if (right == null || left == null) {
				return false;
			}
			Vec3 center = right.lerp(left, 0.5);
			if (age == routine.digits() && particles) {
				DynamaxParticles.burst(client, center, 22, 1.2, 0.1F, random, colors::pick, colors.main);
			}
			digits.held(client, age, center, right, left, particles, random);
			if (age == routine.release()) {
				from = center;
			}
			return true;
		}

		// ---- Vuelo e impacto

		private void trail(Minecraft client, RandomSource random) {
			if (digits == null) {
				// Chispas que se sueltan de la cabeza de cada cinta.
				Vec3 to = target(1.0F);
				float flight = part(age);
				for (int i = 0; i < ZRibbons.count(); i++) {
					float head = ZRibbons.head(i, flight);
					if (head > 0.0F && head < 1.0F) {
						Vec3 at = ribbons.at(i, from, to, head);
						Vec3 out = DynamaxParticles.direction(random).scale(0.3);
						DynamaxParticles.shape(client, i % 2 == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 11, 0.12F,
								life -> at.add(out.scale(life)), MegaColors.WHITE, gold(i), colors.main);
					}
				}
				return;
			}
			for (int i = 0; i < 4; i++) {
				float time = age - i / 4.0F;
				Vec3 at = flight(time, 1.0F);
				Vec3 loose = at.add(DynamaxParticles.direction(random).scale(JOKE_SIZE * 0.4));
				DynamaxParticles.shape(client, i == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 13, i == 0 ? 0.22F : 0.14F,
						life -> loose, MegaColors.WHITE, colors.accent, colors.main);
			}
		}

		private boolean impact(Minecraft client, AbstractClientPlayer player, boolean particles, RandomSource random) {
			int since = age - routine.hit();
			Entity pokemon = pokemon();
			if (since > 0 && pokemon == null && pokemonEntityId >= 0) {
				return false; // se debilitó o salió del combate
			}
			Vec3 feet = pokemon == null ? fallbackTarget.subtract(0.0, 0.8, 0.0) : pokemon.position();
			double height = pokemon == null ? 1.6 : pokemon.getBbHeight();
			double width = pokemon == null ? 1.0 : pokemon.getBbWidth();
			if (digits != null) {
				digits.crown(client, age, target(1.0F), feet, height, random);
			}
			if (particles) {
				if (since == 0) {
					Vec3 center = target(1.0F);
					double reach = 1.6 + height * 0.7;
					DynamaxParticles.burst(client, center, 40, reach, 0.2F, random, i -> i % 2 == 0 ? BLUSH : gold(i), colors.main);
					DynamaxParticles.ringToCamera(client, center, reach * 1.2, 60, 14, 0.15F, this::gold, colors.main);
					DynamaxParticles.groundWave(client, player.clientLevel, feet, 1.5 + width, 24, random, this::gold, colors.main);
				}
				if (since < AURA_TICKS) {
					powerUp(client, feet, height, width * 0.5 + 0.45, since, random);
				}
			}
			return since < (digits == null ? AURA_TICKS : CAMERA_AFTER_HIT) && (particles || since < TAIL_TICKS || digits != null);
		}

		/** La energía entra en él: hélices y columnas de luz que suben, y chispazos. */
		private void powerUp(Minecraft client, Vec3 feet, double height, double radius, int since, RandomSource random) {
			for (int strand = 0; strand < 4; strand++) {
				double start = since * 0.45 + Math.PI * 0.5 * strand;
				DynamaxParticles.shape(client, strand % 2 == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 16,
						strand % 2 == 0 ? 0.15F : 0.09F, life -> {
							double angle = start + life * 3.0;
							double out = radius * (1.0 - life * 0.35);
							return feet.add(Math.cos(angle) * out, 0.1 + life * height * 1.15, Math.sin(angle) * out);
						}, MegaColors.WHITE, gold(strand), colors.main);
			}
			if (since % 3 == 0 && since < AURA_TICKS / 2) {
				double angle = random.nextDouble() * Math.PI * 2.0;
				Vec3 low = feet.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
				Vec3 high = low.add(0.0, height * (0.9 + random.nextDouble() * 0.6), 0.0);
				bolts.beam(() -> low, () -> high, 0.08F, 9, MegaColors.GOLD);
			}
			if (since % 4 == 0) {
				Supplier<Vec3> low = side(feet, radius, height * random.nextDouble() * 0.5, random.nextDouble() * Math.PI * 2.0);
				Supplier<Vec3> high = side(feet, radius, height * (0.6 + random.nextDouble() * 0.5), random.nextDouble() * Math.PI * 2.0);
				bolts.bolt(low, high, 0.05F, 5, colors.pick(since / 4), random);
			}
		}

		private static Supplier<Vec3> side(Vec3 feet, double radius, double up, double angle) {
			Vec3 at = feet.add(Math.cos(angle) * radius, up, Math.sin(angle) * radius);
			return () -> at;
		}

		// ---- Cintas

		private void renderRibbons(WorldRenderContext context, PoseStack matrices, Vec3 camera, float partialTick) {
			float time = age + partialTick;
			if (from == null || digits != null || time >= routine.hit() + TAIL_TICKS) {
				return;
			}
			ribbons.render(matrices.last(), context.consumers().getBuffer(RenderType.debugQuads()), camera, from, target(partialTick),
					part(time), MegaColors.GOLD, colors.main, MegaColors.GOLD, colors.accent);
		}

		/** Parte del vuelo: 1 en el impacto, y sigue subiendo mientras entran las colas. */
		private float part(float time) {
			return (time - routine.release()) / (routine.hit() - routine.release());
		}

		private static Vec3 chest(AbstractClientPlayer player) {
			return player.position().add(0.0, 1.15 * player.getScale(), 0.0);
		}

		private Vec3 joint(AbstractClientPlayer player, ActivatorAnchor anchor, float time, float partialTick) {
			Vec3 relative = AnimationPlayer.anchorPositionAt(routine.animation(), time, anchor);
			return relative == null ? null : MegaKeyMomentEffects.worldPosition(player, relative, partialTick);
		}

		private Vec3 flight(float time, float partialTick) {
			double along = Mth.clamp((time - routine.release()) / (routine.hit() - routine.release()), 0.0F, 1.0F);
			return from.lerp(target(partialTick), along).add(0.0, Math.sin(along * Math.PI) * 0.5, 0.0);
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
