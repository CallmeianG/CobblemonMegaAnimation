package io.github.callmeiang.megaanim.client.camera;

/**
 * Toma de las victorias y derrotas: el recorrido propio de cada animación ({@link CameraPath}) o una de las generales. No
 * está {@link CameraShot#OVERVIEW}, porque al acabar la batalla ya no hay Pokémon. Los nombres, en minúsculas, son parte
 * de sus claves de traducción y del archivo de ajustes: no se deben cambiar.
 */
public enum BattleEndShot {
	OWN(null),
	ORBIT(CameraShot.ORBIT),
	TOP(CameraShot.TOP),
	SIDE(CameraShot.SIDE),
	BEHIND(CameraShot.BEHIND);

	private final CameraShot shot;

	BattleEndShot(CameraShot shot) {
		this.shot = shot;
	}

	/** @return la toma, o {@code null} para el recorrido propio de la animación */
	public CameraShot shot() {
		return shot;
	}
}
