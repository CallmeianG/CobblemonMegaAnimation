package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import io.wispforest.owo.config.annotation.Config;
import io.wispforest.owo.config.annotation.Modmenu;

/**
 * Opciones de este cliente, con owo-lib. Se leen y cambian con {@link MegaAnimConfig}, escrita a mano (no se usa el
 * procesador de anotaciones de owo; {@code wrapperName} es obligatorio en {@code @Config}, pero no genera nada). Si se
 * añade un campo aquí, hay que añadir su opción en {@link MegaAnimConfig}.
 *
 * <ul>
 *   <li>Archivo: {@code config/megaanim-client.json5}.</li>
 *   <li>Pantalla: la genera owo, y {@link Modmenu} la ofrece a Mod Menu si está instalado; si no, se abre con
 *       {@code /megaanim config}.</li>
 *   <li>Textos: claves {@code text.config.megaanim-client.*} en {@code assets/megaanim/lang/}.</li>
 * </ul>
 * Solo se usa a través de {@link io.github.callmeiang.megaanim.client.ClientSettings}.
 */
@Modmenu(modId = MegaAnimMod.MOD_ID)
@Config(name = "megaanim-client", wrapperName = "MegaAnimConfig")
public class MegaAnimConfigModel {

	/** Ver las animaciones de mega (las propias y las de los demás). */
	public boolean animations = true;

	/** Que la cámara se mueva durante la animación de este jugador. */
	public boolean cinematicCamera = true;

	/** Qué toma sigue esa cámara. */
	public CameraShot cameraShot = CameraShot.ORBIT;

	/** Chispas del momento clave. */
	public boolean particles = true;
}
