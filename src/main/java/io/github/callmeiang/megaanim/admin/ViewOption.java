package io.github.callmeiang.megaanim.admin;

/** Lo que se enciende y se apaga en cada apartado del menú de ajustes. */
public enum ViewOption {
	ANIMATIONS("animations", "megaanim.info.animations"),
	CAMERA("camera", "megaanim.info.camera"),
	EFFECTS("effects", "megaanim.admin.effects");

	private final String id;
	private final String nameKey;

	ViewOption(String id, String nameKey) {
		this.id = id;
		this.nameKey = nameKey;
	}

	/** Nombre en los paquetes, en el archivo del mundo y en el comando en inglés: no se debe cambiar. */
	public String id() {
		return id;
	}

	/** @return clave de traducción de su nombre */
	public String nameKey() {
		return nameKey;
	}
}
