package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.github.callmeiang.megaanim.client.camera.GroupShot;
import io.wispforest.owo.config.annotation.Config;
import io.wispforest.owo.config.annotation.Expanded;
import io.wispforest.owo.config.annotation.Nest;

/**
 * Opciones de este cliente, con owo-lib. Se leen y cambian con {@link MegaAnimConfig}, escrita a mano (no se usa el
 * procesador de anotaciones de owo; {@code wrapperName} es obligatorio en {@code @Config}, pero no genera nada). Si se
 * añade un campo aquí, hay que añadir su opción en {@link MegaAnimConfig}.
 *
 * <ul>
 *   <li>Arriba, los ajustes generales: valen para todo. Apagar algo ahí lo apaga en todos los apartados.</li>
 *   <li>Debajo, un apartado por {@link io.github.callmeiang.megaanim.selector.AnimationGroup}.</li>
 *   <li>Archivo: {@code config/megaanim-client.json5}.</li>
 *   <li>Pantalla: la genera owo, con un par de opciones propias ({@link MegaAnimConfigScreen}). Se abre con una tecla
 *       ({@code SettingsScreenOpener}) y, si está instalado, desde Mod Menu.</li>
 *   <li>Textos: claves {@code text.config.megaanim-client.*} en {@code assets/megaanim/lang/}.</li>
 * </ul>
 * Solo se usa a través de {@link io.github.callmeiang.megaanim.client.ClientSettings}.
 */
@Config(name = "megaanim-client", wrapperName = "MegaAnimConfig")
public class MegaAnimConfigModel {

	/** Ver las animaciones (las propias y las de los demás). */
	public boolean animations = true;

	/** Que la cámara se mueva durante la animación de este jugador. */
	public boolean cinematicCamera = true;

	/** Qué toma sigue esa cámara. */
	public CameraShot cameraShot = CameraShot.ORBIT;

	/** Chispas y demás efectos de luz. */
	public boolean particles = true;

	@Nest
	@Expanded
	public Group mega = new Group();

	@Nest
	@Expanded
	public Group tera = new Group();

	@Nest
	@Expanded
	public Group dynamax = new Group();

	@Nest
	@Expanded
	public Group zMove = new Group();

	/** El nombre del campo es el del archivo y el de sus traducciones. */
	@Nest
	@Expanded
	public Group omniRing = new Group();

	@Nest
	@Expanded
	public BattleEndOptions battleEnd = new BattleEndOptions();

	/** Ajustes de un apartado; se suman a los generales. */
	public static class Group {
		public boolean animations = true;
		public boolean cinematicCamera = true;
		public GroupShot cameraShot = GroupShot.GENERAL;
		public boolean particles = true;
	}
}
