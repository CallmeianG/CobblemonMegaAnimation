package io.github.callmeiang.megaanim.client.effects;

import java.util.Locale;

/** Colores de los efectos de la tera según el teratipo. RGB de 0 a 1; elegidos para este mod. */
final class TeraColors {

	/** Tonos del arcoíris: teratipo Astral y anillo del cristal al romperse. */
	private static final float[][] RAINBOW = {
			rgb(0xFF5C6C), rgb(0xFFB347), rgb(0xFFF066), rgb(0x66E889), rgb(0x5AC8FF), rgb(0xB47CFF)};

	/** Color principal del tipo. */
	final float[] main;
	/** Segundo color, para que las formas no sean planas. */
	final float[] accent;
	private final boolean stellar;

	private TeraColors(int main, int accent, boolean stellar) {
		this.main = rgb(main);
		this.accent = rgb(accent);
		this.stellar = stellar;
	}

	/** @param teraType id del teratipo; si no se conoce, colores de cristal (celeste y blanco) */
	static TeraColors of(String teraType) {
		return switch (teraType.toLowerCase(Locale.ROOT)) {
			case "normal" -> new TeraColors(0xD8D2BE, 0xFFFFFF, false);
			case "fire" -> new TeraColors(0xFF5A1F, 0xFFC83D, false);
			case "water" -> new TeraColors(0x2F86FF, 0x7FE3FF, false);
			case "electric" -> new TeraColors(0xFFD21F, 0xFFF7A0, false);
			case "grass" -> new TeraColors(0x3FCB4A, 0xC2FF6B, false);
			case "ice" -> new TeraColors(0x6FE3F2, 0xE2FDFF, false);
			case "fighting" -> new TeraColors(0xE03A3A, 0xFF9C5A, false);
			case "poison" -> new TeraColors(0xA93DE0, 0xF08CFF, false);
			case "ground" -> new TeraColors(0xD9A23F, 0xFFE09A, false);
			case "flying" -> new TeraColors(0x8AA8FF, 0xE3ECFF, false);
			case "psychic" -> new TeraColors(0xFF4F92, 0xFFB3D4, false);
			case "bug" -> new TeraColors(0x9CCB1F, 0xEAFF7A, false);
			case "rock" -> new TeraColors(0xBFA15A, 0xF2E2B0, false);
			case "ghost" -> new TeraColors(0x6B4CC4, 0xC3A6FF, false);
			case "dragon" -> new TeraColors(0x5146F0, 0x9FB4FF, false);
			case "dark" -> new TeraColors(0x5B4A66, 0xC46BFF, false);
			case "steel" -> new TeraColors(0x8FA9BD, 0xEAF6FF, false);
			case "fairy" -> new TeraColors(0xFF7AD1, 0xFFD6F2, false);
			case "stellar" -> new TeraColors(0x5AC8FF, 0xFFFFFF, true);
			default -> new TeraColors(0x6FE3F2, 0xFFFFFF, false);
		};
	}

	/** Color para la pieza {@code i} de una forma: alterna los dos del tipo; en Astral recorre el arcoíris. */
	float[] pick(int i) {
		return stellar ? rainbow(i) : i % 2 == 0 ? main : accent;
	}

	static float[] rainbow(int i) {
		return RAINBOW[Math.floorMod(i, RAINBOW.length)];
	}

	private static float[] rgb(int hex) {
		return new float[] {(hex >> 16 & 0xFF) / 255.0F, (hex >> 8 & 0xFF) / 255.0F, (hex & 0xFF) / 255.0F};
	}
}
