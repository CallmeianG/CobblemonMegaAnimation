package io.github.callmeiang.megaanim.client.camera;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.Optional;

/**
 * Busca, en el cliente, al Pokémon que se está megaevolucionando, para las tomas que lo encuadran
 * ({@link CameraShot#BEHIND}, {@link CameraShot#OVERVIEW}).
 *
 * <p><b>Frágil y aproximado</b> (única clase de la cámara que usa la API de Cobblemon): el cliente no sabe de quién
 * es cada Pokémon, así que toma el Pokémon en combate ({@code PokemonEntity.isBattling()}, que lee un dato sincronizado
 * con el cliente) más cercano al jugador. En un combate normal es el suyo, porque sale justo delante de él. Si no hay
 * ninguno, o la API cambia, la toma supone que el Pokémon está delante del jugador.</p>
 */
final class BattlePokemonLocator {

	/** Distancia máxima, en bloques, a la que se busca. */
	private static final double SEARCH_RADIUS = 16.0;

	private static boolean warned;

	private BattlePokemonLocator() {
	}

	static Optional<PokemonEntity> find(ClientLevel level, Player player) {
		try {
			AABB area = player.getBoundingBox().inflate(SEARCH_RADIUS);
			return level.getEntitiesOfClass(PokemonEntity.class, area, PokemonEntity::isBattling).stream()
					.min(Comparator.comparingDouble(pokemon -> pokemon.distanceToSqr(player)));
		} catch (LinkageError e) {
			if (!warned) {
				warned = true;
				MegaAnimMod.LOGGER.warn("No se pudo buscar al Pokémon para la cámara (¿cambió Cobblemon?): {}", e.toString());
			}
			return Optional.empty();
		}
	}
}
