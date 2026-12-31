package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.battleend.BattleEndAnimations;
import io.github.callmeiang.megaanim.battleend.BattleEndChoices;
import io.github.callmeiang.megaanim.battleend.Outcome;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import io.github.callmeiang.megaanim.client.BattleEndPreferences;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.CustomAnimations;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Elegir la animación de victoria y la de derrota: una al azar, ninguna, una del mod o un archivo propio
 * ({@link CustomAnimations}), que se puede añadir soltándolo encima de la ventana. A la derecha, el jugador la hace; esa
 * vista previa solo la ve él.
 *
 * <p>Lo elegido se guarda, y se manda al servidor, al cerrar la pantalla: no a cada clic.</p>
 */
public final class BattleEndScreen extends Screen {

	private static final String KEY = "megaanim.battle_end.";
	private static final int TOP = 48;
	private static final int BOTTOM = 34;
	private static final int ROW_HEIGHT = 18;
	private static final int MARGIN = 10;
	/** Líneas de texto que caben bajo la vista previa. */
	private static final int TEXT_HEIGHT = 50;
	/** Pausa entre una repetición y la siguiente. */
	private static final int REPLAY_PAUSE_TICKS = 12;
	private static final int GRAY = 0xFFA0A0A0;
	private static final int BLUE = 0xFF8FE3FF;
	private static final int RED = 0xFFFF6B6B;

	private final Screen parent;
	private final Map<Outcome, String> choices = new EnumMap<>(Outcome.class);
	private Outcome tab;
	private ChoiceList list;
	private Component status = Component.empty();
	/** Qué se está enseñando, cuánto dura y qué le pasa al archivo, si le pasa algo. */
	private ResourceLocation preview;
	private int previewTicks;
	private int sincePlayed;
	private Optional<String> problem = Optional.empty();
	/** Se recargaron los archivos: hay que volver a mandar el elegido aunque se llame igual. */
	private boolean reloaded;

	public BattleEndScreen(Screen parent, Outcome tab) {
		super(Component.translatable(KEY + "title"));
		this.parent = parent;
		this.tab = tab;
		for (Outcome outcome : Outcome.values()) {
			choices.put(outcome, ClientSettings.battleEndChoice(outcome));
		}
	}

	/** Cómo se llama en el menú el valor de un ajuste. */
	static Component choiceName(Outcome outcome, String choice) {
		if (choice.startsWith(BattleEndPreferences.CUSTOM_PREFIX)) {
			return Component.literal(choice.substring(BattleEndPreferences.CUSTOM_PREFIX.length()));
		}
		if (choice.equals(BattleEndChoices.NONE)) {
			return Component.translatable(KEY + "none");
		}
		// Un nombre desconocido (archivo editado a mano) se comporta como «al azar».
		return BattleEndAnimations.byName(outcome, choice).isPresent()
				? Component.translatable(KEY + outcome.id() + "." + choice) : Component.translatable(KEY + "random");
	}

	private Component description() {
		String choice = choices.get(tab);
		if (choice.startsWith(BattleEndPreferences.CUSTOM_PREFIX)) {
			return Component.translatable(problem.orElse(KEY + "custom.desc"));
		}
		if (choice.equals(BattleEndChoices.NONE)) {
			return Component.translatable(KEY + "none.desc");
		}
		return Component.translatable(BattleEndAnimations.byName(tab, choice).isPresent()
				? KEY + tab.id() + "." + choice + ".desc" : KEY + "random.desc");
	}

	@Override
	protected void init() {
		int tabWidth = 110;
		for (Outcome outcome : Outcome.values()) {
			int x = outcome == Outcome.VICTORY ? width / 2 - tabWidth - 2 : width / 2 + 2;
			Button button = addRenderableWidget(Button.builder(Component.translatable(KEY + "tab." + outcome.id()), b -> {
				tab = outcome;
				status = Component.empty();
				rebuildWidgets();
			}).bounds(x, 22, tabWidth, 20).build());
			button.active = tab != outcome;
		}

		list = addRenderableWidget(new ChoiceList(listWidth(), height - TOP - BOTTOM));
		list.setX(MARGIN);
		list.fill();

		int buttonWidth = Math.min(130, (width - MARGIN * 2 - 8) / 3);
		int x = width / 2 - (buttonWidth * 3 + 8) / 2;
		addRenderableWidget(Button.builder(Component.translatable(KEY + "open_folder"), b -> Util.getPlatform().openPath(CustomAnimations.folder()))
				.bounds(x, height - 27, buttonWidth, 20).build());
		addRenderableWidget(Button.builder(Component.translatable(KEY + "reload"), b -> {
			reloaded = true;
			status = Component.empty();
			rebuildWidgets();
		}).bounds(x + buttonWidth + 4, height - 27, buttonWidth, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(x + (buttonWidth + 4) * 2, height - 27, buttonWidth, 20).build());
		showPreview();
	}

	private int listWidth() {
		return (width - MARGIN * 3) / 2;
	}

	private void choose(String choice) {
		if (!choice.equals(choices.put(tab, choice))) {
			status = Component.empty();
			showPreview();
		}
	}

	// ---- Vista previa

	private void showPreview() {
		stopPreview();
		problem = Optional.empty();
		String choice = choices.get(tab);
		if (choice.startsWith(BattleEndPreferences.CUSTOM_PREFIX)) {
			CustomAnimations.Loaded loaded = CustomAnimations.load(choice.substring(BattleEndPreferences.CUSTOM_PREFIX.length()));
			problem = loaded.problem();
			if (problem.isEmpty()) {
				preview = CustomAnimations.previewId();
				previewTicks = loaded.durationTicks();
			}
		} else {
			BattleEndAnimations.byName(tab, choice).ifPresent(entry -> {
				preview = entry.animation();
				previewTicks = entry.durationTicks();
			});
		}
		playPreview();
	}

	private void playPreview() {
		sincePlayed = 0;
		LocalPlayer player = Minecraft.getInstance().player;
		// Si el jugador está en plena animación de verdad, no se toca.
		if (player != null && preview != null && !AnimationPlayer.isPlaying(player)) {
			AnimationPlayer.play(player, preview, 0, -1, -1);
		}
	}

	private void stopPreview() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && preview != null && preview.equals(AnimationPlayer.currentAnimation(player))) {
			AnimationPlayer.stop(player);
		}
		preview = null;
	}

	@Override
	public void tick() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || preview == null) {
			return;
		}
		if (++sincePlayed >= previewTicks && preview.equals(AnimationPlayer.currentAnimation(player))) {
			AnimationPlayer.stop(player); // un bucle no se acaba solo
		}
		if (sincePlayed >= previewTicks + REPLAY_PAUSE_TICKS) {
			playPreview();
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFFFF);

		int left = MARGIN * 2 + listWidth();
		int right = width - MARGIN;
		int bottom = height - BOTTOM - TEXT_HEIGHT;
		graphics.fill(left, TOP, right, bottom, 0x90000000);
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			graphics.drawWordWrap(font, Component.translatable(KEY + "no_player"), left + 8, TOP + 8, right - left - 16, GRAY);
		} else {
			// Pequeño, para que quepan los saltos y los brazos en alto.
			int size = Math.min(bottom - TOP, right - left) / 4;
			InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left, TOP, right, bottom, size, 0.0625F, mouseX, mouseY, player);
		}

		Component text = status.getString().isEmpty() ? description() : status;
		graphics.drawWordWrap(font, text, left, bottom + 5, right - left, problem.isPresent() && status.getString().isEmpty() ? RED : GRAY);
		graphics.drawWordWrap(font, Component.translatable(KEY + "drop_hint"), left, bottom + 28, right - left, BLUE);
	}

	/** El juego sigue: en pausa no se moverían las animaciones. */
	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---- Archivos y cierre

	@Override
	public void onFilesDrop(List<Path> files) {
		Optional<String> added = CustomAnimations.add(files);
		added.ifPresent(name -> choices.put(tab, BattleEndPreferences.CUSTOM_PREFIX + name));
		rebuildWidgets();
		status = added.<Component>map(name -> Component.translatable(KEY + "added", name))
				.orElseGet(() -> Component.translatable(KEY + "add_failed").withStyle(ChatFormatting.RED));
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().setScreen(parent);
	}

	@Override
	public void removed() {
		stopPreview();
		for (Outcome outcome : Outcome.values()) {
			String choice = choices.get(outcome);
			if (!choice.equals(ClientSettings.battleEndChoice(outcome))) {
				ClientSettings.setBattleEndChoice(outcome, choice);
			} else if (reloaded && choice.startsWith(BattleEndPreferences.CUSTOM_PREFIX)) {
				BattleEndPreferences.send(outcome);
			}
		}
		reloaded = false;
	}

	private final class ChoiceList extends ObjectSelectionList<ChoiceList.Row> {

		private ChoiceList(int width, int height) {
			super(Minecraft.getInstance(), width, height, TOP, ROW_HEIGHT);
		}

		private void fill() {
			List<Row> rows = new ArrayList<>();
			rows.add(new Row(BattleEndChoices.RANDOM));
			rows.add(new Row(BattleEndChoices.NONE));
			BattleEndAnimations.of(tab).forEach(entry -> rows.add(new Row(entry.name())));
			CustomAnimations.names().forEach(name -> rows.add(new Row(BattleEndPreferences.CUSTOM_PREFIX + name)));
			replaceEntries(rows);
			rows.stream().filter(row -> row.choice.equals(choices.get(tab))).findFirst().ifPresent(row -> {
				super.setSelected(row);
				centerScrollOn(row);
			});
		}

		@Override
		public void setSelected(Row row) {
			super.setSelected(row);
			if (row != null) {
				choose(row.choice);
			}
		}

		@Override
		public int getRowWidth() {
			return width - 16;
		}

		@Override
		protected int getScrollbarPosition() {
			return getX() + width - 6;
		}

		private final class Row extends ObjectSelectionList.Entry<Row> {
			private final String choice;
			private final Component name;

			private Row(String choice) {
				this.choice = choice;
				this.name = choiceName(tab, choice);
			}

			@Override
			public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY,
							   boolean hovered, float partialTick) {
				boolean own = choice.startsWith(BattleEndPreferences.CUSTOM_PREFIX);
				boolean special = choice.equals(BattleEndChoices.RANDOM) || choice.equals(BattleEndChoices.NONE);
				int color = own ? BLUE : special ? 0xFFFFE08A : 0xFFFFFFFF;
				String text = font.plainSubstrByWidth(name.getString(), rowWidth - 10);
				graphics.drawString(font, text, left + 4, top + (rowHeight - 8) / 2, color);
			}

			@Override
			public Component getNarration() {
				return Component.translatable("narrator.select", name);
			}
		}
	}
}
