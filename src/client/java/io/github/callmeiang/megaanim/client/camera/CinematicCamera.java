package io.github.callmeiang.megaanim.client.camera;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Estado y reglas de la cámara cinemática: mientras dura la animación del jugador local, la cámara pasa a tercera
 * persona y sigue la toma elegida en los ajustes ({@link CameraShot}). Quien mueve la cámara es {@code CameraMixin}.
 */
public final class CinematicCamera {

	/** Hasta cuántos ticks se sigue buscando al Pokémon si al empezar no estaba (puede tardar en salir). */
	private static final int SEARCH_TICKS = 40;
	/** Lo que tarda en pasar al encuadre final: llega justo cuando aparece el símbolo. */
	private static final int FINALE_MOVE_TICKS = 22;
	/**
	 * Lo que dura el final en pantalla: 22 ticks de espirales, 20 del símbolo y un respiro. Algunas animaciones acaban
	 * antes; la cámara espera igualmente, para no perderse el símbolo.
	 */
	private static final int FINALE_TICKS = 46;
	private static final int NO_FINALE = -1;
	/** Lo que tarda en pasar del jugador al plano general con el Pokémon ({@link #followPokemon}). */
	private static final int FOLLOW_MOVE_TICKS = 22;

	/** Campo de visión para el que están pensadas las tomas. */
	private static final double DESIGN_FOV = 70.0;
	/** Cuánto tarda en volver a alejarse después de que un bloque la acercara, en ticks. */
	private static final float ZOOM_RECOVER_TICKS = 6.0F;

	private static boolean active;
	private static CameraType previousType;
	private static LocalPlayer target;
	private static ClientLevel targetLevel;
	private static CameraShot shot = CameraShot.ORBIT;
	/** Recorrido propio de la animación, que sustituye a la toma ({@link #startPath}), o nulo. */
	private static CameraPath path;
	/** El Pokémon que tiene en cuenta la toma, si se encontró. */
	private static PokemonEntity pokemon;
	/** Tamaño del Pokémon, suavizado: al megaevolucionar cambia de golpe. */
	private static float pokemonHeight;
	private static float previousPokemonHeight;
	private static float pokemonWidth;
	private static float previousPokemonWidth;
	private static float startYaw;
	private static int side;
	private static int elapsedTicks;
	private static int durationTicks;
	/** Tick en el que empieza el final, o {@link #NO_FINALE} si aún no se sabe (o no habrá). */
	private static int finaleAt;
	/** Tera: ticks en que la cámara empieza a irse al plano general y en que termina, o 0 si no lo hace. */
	private static int followAt;
	private static int followUntil;
	/** Tick en que vuelve al jugador, o 0 si no vuelve ({@link #comeBack}). */
	private static int backAt;
	private static AnimationGroup group = AnimationGroup.OTHER;
	private static double crystalScale;
	/** Dinamax: tamaño que tendrá como poco el Pokémon ({@link #followGiant}), o 0 si no es un Dinamax. */
	private static double giantHeight;
	private static double giantWidth;
	/** Que la toma giratoria no se vaya al costado ({@link #keepInFront}). */
	private static boolean inFront;
	/** Parte de la distancia deseada que dejan libre los bloques (0 a 1), suavizada. */
	private static float clearance;
	private static float clearanceTime;

	private CinematicCamera() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(CinematicCamera::tick);
	}

	/**
	 * Empieza (o reinicia) la toma elegida en los ajustes alrededor del jugador local.
	 *
	 * @param duration duración de la animación, sin contar la pausa
	 * @param keyTick  tick del momento clave, o negativo si no tiene
	 * @param hold     si la animación espera en el momento clave hasta {@link #released}
	 * @param animationGroup apartado del menú que dice qué toma toca
	 */
	public static void start(int duration, int keyTick, boolean hold, AnimationGroup animationGroup) {
		begin(duration, keyTick, hold, animationGroup, ClientSettings.cameraShot(animationGroup), null);
	}

	/**
	 * Victorias y derrotas: sigue el recorrido propio de la animación o la toma elegida en su apartado. No busca al
	 * Pokémon, porque la batalla ya ha acabado.
	 *
	 * @param victory si es de victoria, para las que no tienen recorrido propio
	 */
	public static void startPath(int duration, ResourceLocation animation, boolean victory) {
		CameraShot chosen = ClientSettings.battleEndShot().shot();
		begin(duration, NO_FINALE, false, AnimationGroup.BATTLE_END, chosen == null ? CameraShot.ORBIT : chosen,
				chosen == null ? CameraPath.of(animation, victory) : null);
	}

	private static void begin(int duration, int keyTick, boolean hold, AnimationGroup animationGroup, CameraShot wanted,
							  CameraPath wantedPath) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null || duration <= 0) {
			return;
		}
		// Si ya estábamos en marcha, la vista que hay que devolver sigue siendo la original.
		if (!active) {
			previousType = client.options.getCameraType();
		}
		client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		target = client.player;
		targetLevel = client.level;
		group = animationGroup;
		shot = wanted;
		path = wantedPath;
		startYaw = client.player.getYRot();
		elapsedTicks = 0;
		durationTicks = duration;
		finaleAt = hold || keyTick < 0 ? NO_FINALE : keyTick;
		followAt = 0;
		followUntil = 0;
		giantHeight = 0.0;
		giantWidth = 0.0;
		backAt = 0;
		inFront = false;
		clearance = 1.0F;
		clearanceTime = 0.0F;
		setPokemon(findPokemon(client));
		side = clearestSide();
		active = true;
	}

	/**
	 * Tera y movimientos Z: desde el tick {@code at} la cámara pasa a un plano general con el jugador y su Pokémon, y se queda hasta
	 * {@code until} para que se vean el cristal y la transformación.
	 *
	 * @param scale tamaño del cristal
	 */
	public static void followPokemon(PokemonEntity found, double scale, int at, int until) {
		if (active) {
			setPokemon(found);
			crystalScale = scale;
			followAt = at;
			followUntil = until;
		}
	}

	/**
	 * Dinamax: como {@link #followPokemon}, pero la cámara se va alejando mientras el Pokémon crece, según su tamaño real.
	 *
	 * @param height alto que tendrá como poco
	 * @param width  ancho que tendrá como poco
	 */
	public static void followGiant(PokemonEntity found, double height, double width, int at, int until) {
		if (active) {
			followPokemon(found, 1.0, at, until);
			giantHeight = height;
			giantWidth = width;
		}
	}

	/** Movimientos Z con gesto final: después de {@link #followPokemon}, la cámara vuelve al jugador desde el tick {@code at}. */
	public static void comeBack(int at) {
		backAt = active ? at : 0;
	}

	/** Movimientos Z: la toma giratoria se queda más de frente, porque de costado no se entendería el baile. */
	public static void keepInFront() {
		inFront = active;
	}

	/** El Pokémon terminó de transformarse: la cámara pasa al encuadre final. */
	public static void released() {
		if (active && finaleAt == NO_FINALE) {
			finaleAt = elapsedTicks;
		}
	}

	/** Corta la toma y devuelve la vista anterior, salvo que el jugador la haya cambiado con F5. */
	public static void stop() {
		if (!active) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
			client.options.setCameraType(previousType);
		}
		active = false;
		target = null;
		targetLevel = null;
		path = null;
		pokemon = null;
	}

	/** @return si la cámara debe moverse ahora mismo */
	public static boolean isActive() {
		// Si el jugador pulsa F5, manda su elección desde el primer fotograma.
		return active && Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
	}

	/** @return dónde va la cámara en este fotograma, con el foco ya fuera de los bloques */
	public static CameraShot.Framing framing(float partialTick) {
		float ticks = elapsedTicks + partialTick;
		float finale = finaleAt == NO_FINALE ? 0.0F : Mth.clamp((ticks - finaleAt) / FINALE_MOVE_TICKS, 0.0F, 1.0F);
		CameraShot.Input input = input(partialTick, ticks, (float) Mth.smoothstep(finale), side);
		CameraShot.Framing framing = path != null ? path.frame(input) : shot.frame(input);
		if (followUntil > 0 && ticks > followAt) {
			float moved = (float) Mth.smoothstep(Mth.clamp((ticks - followAt) / FOLLOW_MOVE_TICKS, 0.0F, 1.0F));
			if (backAt > 0) {
				moved *= 1.0F - (float) Mth.smoothstep(Mth.clamp((ticks - backAt) / FOLLOW_MOVE_TICKS, 0.0F, 1.0F));
			}
			framing = mix(moved, framing, giantHeight > 0.0 ? CameraShot.giant(input, giantHeight, giantWidth)
					: CameraShot.crystal(input, crystalScale));
		}
		return place(framing);
	}

	private static CameraShot.Framing mix(float t, CameraShot.Framing from, CameraShot.Framing to) {
		return new CameraShot.Framing(from.focus().lerp(to.focus(), t), Mth.rotLerp(t, from.yaw(), to.yaw()),
				Mth.lerp(t, from.pitch(), to.pitch()), Mth.lerp(t, from.distance(), to.distance()),
				Mth.lerp(t, from.shoulder(), to.shoulder()));
	}

	/**
	 * Suaviza los choques con bloques: se acerca en el acto, para no atravesarlos, pero vuelve a alejarse poco a poco.
	 *
	 * @param wanted distancia de la toma
	 * @param free   distancia que dejan libre los bloques
	 * @return distancia que se usa en este fotograma
	 */
	public static float smoothZoom(float wanted, float free, float partialTick) {
		float now = elapsedTicks + partialTick;
		float passed = Math.max(0.0F, now - clearanceTime);
		clearanceTime = now;
		float ratio = wanted <= 0.0F ? 1.0F : Math.min(1.0F, free / wanted);
		clearance = ratio <= clearance ? ratio
				: ratio + (clearance - ratio) * (float) Math.exp(-passed / ZOOM_RECOVER_TICKS);
		return wanted * clearance;
	}

	private static CameraShot.Input input(float partialTick, float ticks, float finale, int cameraSide) {
		return new CameraShot.Input(target.getPosition(partialTick), target.getScale(), startYaw, ticks, finale,
				cameraSide, pokemon == null ? null : pokemon.getPosition(partialTick),
				Mth.lerp(partialTick, previousPokemonHeight, pokemonHeight),
				Mth.lerp(partialTick, previousPokemonWidth, pokemonWidth), inFront);
	}

	/** Aplica el hombro y el campo de visión del jugador, y saca el foco de los bloques (techos bajos, paredes). */
	private static CameraShot.Framing place(CameraShot.Framing wanted) {
		Vec3 right = Vec3.directionFromRotation(0.0F, wanted.yaw() + 90.0F);
		Vec3 chest = target.getPosition(1.0F).add(0.0, target.getBbHeight() * 0.6, 0.0);
		Vec3 focus = clip(chest, wanted.focus());
		focus = clip(focus, focus.add(right.scale(wanted.shoulder() * target.getScale())));
		return new CameraShot.Framing(focus, wanted.yaw(), wanted.pitch(), wanted.distance() * fovFactor(), 0.0F);
	}

	/** Con un campo de visión amplio todo se ve más pequeño: hay que acercarse, y al revés. */
	private static float fovFactor() {
		double fov = Minecraft.getInstance().options.fov().get();
		double factor = Math.tan(Math.toRadians(DESIGN_FOV / 2.0)) / Math.tan(Math.toRadians(fov / 2.0));
		return (float) Mth.clamp(factor, 0.6, 1.6);
	}

	/** @return el punto más lejano del recorrido antes de un bloque, con un pequeño margen */
	private static Vec3 clip(Vec3 from, Vec3 to) {
		HitResult hit = targetLevel.clip(
				new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target));
		if (hit.getType() == HitResult.Type.MISS) {
			return to;
		}
		double length = from.distanceTo(to);
		double free = Math.max(0.0, hit.getLocation().distanceTo(from) - 0.25);
		return length < 1.0E-4 ? from : from.lerp(to, free / length);
	}

	/** Elige el lado con menos bloques y sin el Pokémon en medio; si empatan, la derecha del jugador. */
	private static int clearestSide() {
		return openness(1) + 0.1 >= openness(-1) ? 1 : -1;
	}

	private static double openness(int cameraSide) {
		double total = 0.0;
		float[][] moments = {{0.0F, 0.0F}, {75.0F, 0.0F}, {120.0F, 1.0F}};
		for (float[] moment : moments) {
			CameraShot.Framing framing = place(shot.frame(input(1.0F, moment[0], moment[1], cameraSide)));
			Vec3 camera = framing.focus().subtract(
					Vec3.directionFromRotation(framing.pitch(), framing.yaw()).scale(framing.distance()));
			total += clip(framing.focus(), camera).distanceTo(framing.focus()) / Math.max(0.1F, framing.distance());
			if (pokemon != null && pokemon.getBoundingBox().inflate(0.5).contains(camera)) {
				total -= 1.0;
			}
		}
		return total;
	}

	private static PokemonEntity findPokemon(Minecraft client) {
		return group == AnimationGroup.BATTLE_END ? null : BattlePokemonLocator.find(client.level, client.player).orElse(null);
	}

	private static void setPokemon(PokemonEntity found) {
		pokemon = found;
		if (found != null) {
			pokemonHeight = previousPokemonHeight = found.getBbHeight();
			pokemonWidth = previousPokemonWidth = found.getBbWidth();
		}
	}

	private static void tick(Minecraft client) {
		if (!active) {
			return;
		}
		// Muerte, desconexión, cambio de mundo o F5.
		if (client.player != target || client.level != targetLevel || !target.isAlive() || !isActive()) {
			stop();
			return;
		}
		// Si el Pokémon desaparece (o aún no había salido), se vuelve a buscar un rato.
		if ((pokemon == null || pokemon.isRemoved()) && elapsedTicks < SEARCH_TICKS) {
			setPokemon(findPokemon(client));
		}
		// En pausa la animación no avanza, así que la cámara tampoco.
		if (client.isPaused()) {
			return;
		}
		elapsedTicks++;
		if (pokemon != null) {
			previousPokemonHeight = pokemonHeight;
			previousPokemonWidth = pokemonWidth;
			pokemonHeight = Mth.lerp(0.15F, pokemonHeight, pokemon.getBbHeight());
			pokemonWidth = Mth.lerp(0.15F, pokemonWidth, pokemon.getBbWidth());
		}
		// Sin partículas no hay símbolo que esperar.
		boolean showingFinale = finaleAt != NO_FINALE && ClientSettings.particlesEnabled(group)
				&& elapsedTicks < finaleAt + FINALE_TICKS;
		if (elapsedTicks >= durationTicks && !AnimationPlayer.isPlaying(target) && !showingFinale
				&& elapsedTicks >= followUntil) {
			stop();
		}
	}
}
