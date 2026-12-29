package io.github.callmeiang.megaanim.battleend;

import java.util.Optional;

/** Cómo acabó la batalla para un jugador. El id está en la red, en los ajustes y en los nombres de las animaciones. */
public enum Outcome {
	VICTORY("victory"),
	DEFEAT("defeat");

	private final String id;

	Outcome(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public static Optional<Outcome> byId(String id) {
		for (Outcome outcome : values()) {
			if (outcome.id.equals(id)) {
				return Optional.of(outcome);
			}
		}
		return Optional.empty();
	}
}
