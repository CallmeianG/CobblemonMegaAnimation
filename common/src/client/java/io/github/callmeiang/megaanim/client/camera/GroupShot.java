package io.github.callmeiang.megaanim.client.camera;

/**
 * Toma de un apartado del menú: la general o una propia. Los nombres, en minúsculas, son parte de sus claves de
 * traducción y del archivo de ajustes: no se deben cambiar.
 */
public enum GroupShot {
	GENERAL(null),
	ORBIT(CameraShot.ORBIT),
	TOP(CameraShot.TOP),
	SIDE(CameraShot.SIDE),
	BEHIND(CameraShot.BEHIND),
	OVERVIEW(CameraShot.OVERVIEW);

	private final CameraShot shot;

	GroupShot(CameraShot shot) {
		this.shot = shot;
	}

	public CameraShot or(CameraShot general) {
		return shot == null ? general : shot;
	}
}
