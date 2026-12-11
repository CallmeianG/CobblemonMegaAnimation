package io.github.callmeiang.megaanim.client.camera;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.ClientSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Estado y reglas de la cámara cinemática: mientras dura la animación del jugador local, la cámara pasa a tercera
 * persona y sigue la toma elegida en los ajustes ({@link CameraShot}). Quien mueve la cámara es {@code CameraMixin}.
 */
public final class CinematicCamera {

	/** Hasta cuántos ticks se sigue buscando al Pokémon si al empezar no estaba (puede tardar en salir). */
	private static final int SEARCH_TICKS = 40;

	private static boolean active;
	private static CameraType previousType;
	private static LocalPlayer target;
	private static ClientLevel targetLevel;
	private static CameraShot shot = CameraShot.ORBIT;
	/** El Pokémon que encuadra la toma, si la toma lo sigue y se encontró. */
	private static PokemonEntity pokemon;
	private static float startYaw;
	private static int elapsedTicks;
	private static int durationTicks;

	private CinematicCamera() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(CinematicCamera::tick);
	}

	/** Empieza (o reinicia) la toma elegida en los ajustes alrededor del jugador local. */
	public static void start(int duration) {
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
		shot = ClientSettings.cameraShot();
		pokemon = shot.followsPokemon() ? BattlePokemonLocator.find(client.level, client.player).orElse(null) : null;
		startYaw = client.player.getYRot();
		elapsedTicks = 0;
		durationTicks = duration;
		active = true;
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
		pokemon = null;
	}

	/** @return si la cámara debe moverse ahora mismo */
	public static boolean isActive() {
		// Si el jugador pulsa F5, manda su elección desde el primer fotograma.
		return active && Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
	}

	/** @return dónde va la cámara en este fotograma, arrancando y frenando suave */
	public static CameraShot.Framing framing(float partialTick) {
		float progress = Math.min((elapsedTicks + partialTick) / durationTicks, 1.0F);
		// Curva seno de entrada y salida: sin tirones al empezar ni al terminar.
		float eased = (1.0F - (float) Math.cos(Math.PI * progress)) / 2.0F;
		Vec3 pokemonCenter = null;
		double pokemonHeight = 0.0;
		if (pokemon != null) {
			pokemonHeight = pokemon.getBbHeight();
			pokemonCenter = pokemon.getPosition(partialTick).add(0.0, pokemonHeight / 2.0, 0.0);
		}
		return shot.frame(new CameraShot.Input(target.getEyePosition(partialTick), target.getPosition(partialTick),
				startYaw, eased, pokemonCenter, pokemonHeight));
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
		if (shot.followsPokemon() && (pokemon == null || pokemon.isRemoved()) && elapsedTicks < SEARCH_TICKS) {
			pokemon = BattlePokemonLocator.find(client.level, target).orElse(null);
		}
		// En pausa la animación no avanza, así que la cámara tampoco.
		if (!client.isPaused()) {
			elapsedTicks++;
		}
		// Si la animación sigue (su pausa en el momento clave duró más de lo previsto), la cámara espera
		// quieta al final de su recorrido hasta que acabe.
		if (elapsedTicks >= durationTicks && !AnimationPlayer.isPlaying(target)) {
			stop();
		}
	}
}
