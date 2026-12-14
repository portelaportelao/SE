package com.cursedeyes.ui;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.PlayerColorEntry;
import com.cursedeyes.config.SilhouetteStyle;
import com.cursedeyes.config.VisionMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Organized in-game configuration screen for Cursed Eyes with 6 categories,
 * live color swatches, sliders, toggles, and individual player override management.
 */
public class CursedEyesConfigScreen extends Screen {
	private enum Tab {
		GENERAL("cursed-eyes.config.tab.general"),
		CLOSED_EYES("cursed-eyes.config.tab.closed"),
		OPEN_EYES("cursed-eyes.config.tab.open"),
		ENTITIES("cursed-eyes.config.tab.entities"),
		PLAYERS("cursed-eyes.config.tab.players"),
		ACCESSIBILITY("cursed-eyes.config.tab.accessibility");

		final String translationKey;

		Tab(String translationKey) {
			this.translationKey = translationKey;
		}
	}

	private record ColorSwatch(int x, int y, int size, IntSupplier colorSupplier) {
	}

	private record SectionLabel(int x, int y, Component text, int color) {
	}

	private final Screen parent;
	private CursedEyesConfig draft;
	private Tab currentTab = Tab.GENERAL;
	private int page = 0;

	private final List<ColorSwatch> swatches = new ArrayList<>();
	private final List<SectionLabel> labels = new ArrayList<>();

	// Player override add-form state
	private String newPlayerUuid = "";
	private String newPlayerName = "";
	private String newPlayerColorHex = "#FDE047";
	private Component statusBanner = Component.empty();

	public CursedEyesConfigScreen(Screen parent) {
		super(Component.translatable("cursed-eyes.config.title"));
		this.parent = parent;
		this.draft = ConfigManager.get().copy();
	}

	@Override
	protected void init() {
		clearWidgets();
		swatches.clear();
		labels.clear();

		int centerX = this.width / 2;
		int tabCount = Tab.values().length;
		int tabW = Math.min(108, Math.max(70, (this.width - 28) / tabCount - 3));
		int totalTabsW = tabCount * (tabW + 3) - 3;
		int tabStartX = centerX - totalTabsW / 2;

		for (int i = 0; i < tabCount; i++) {
			Tab tab = Tab.values()[i];
			boolean active = tab == currentTab;
			Component label = Component.translatable(tab.translationKey)
				.withStyle(active ? ChatFormatting.GOLD : ChatFormatting.GRAY);
			Button btn = Button.builder(label, b -> {
				currentTab = tab;
				page = 0;
				statusBanner = Component.empty();
				rebuildWidgets();
			}).bounds(tabStartX + i * (tabW + 3), 26, tabW, 20).build();
			btn.active = !active;
			addRenderableWidget(btn);
		}

		int panelW = Math.min(430, this.width - 24);
		int leftX = centerX - panelW / 2;
		int startY = 56;

		switch (currentTab) {
			case GENERAL -> buildGeneralTab(leftX, startY, panelW);
			case CLOSED_EYES -> buildClosedEyesTab(leftX, startY, panelW);
			case OPEN_EYES -> buildOpenEyesTab(leftX, startY, panelW);
			case ENTITIES -> buildEntitiesTab(leftX, startY, panelW);
			case PLAYERS -> buildPlayersTab(leftX, startY, panelW);
			case ACCESSIBILITY -> buildAccessibilityTab(leftX, startY, panelW);
		}

		int bottomY = this.height - 28;
		int btnW = Math.min(115, (panelW - 12) / 3);
		addRenderableWidget(Button.builder(
			Component.translatable("cursed-eyes.config.reset"),
			b -> {
				draft = new CursedEyesConfig();
				statusBanner = Component.translatable("cursed-eyes.config.reset_done").withStyle(ChatFormatting.YELLOW);
				rebuildWidgets();
			}
		).bounds(centerX - (btnW * 3 + 12) / 2, bottomY, btnW, 20).build());

		addRenderableWidget(Button.builder(
			Component.translatable("cursed-eyes.config.cancel"),
			b -> onClose()
		).bounds(centerX - btnW / 2, bottomY, btnW, 20).build());

		addRenderableWidget(Button.builder(
			Component.translatable("cursed-eyes.config.save").withStyle(ChatFormatting.GREEN),
			b -> {
				ConfigManager.set(draft);
				onClose();
			}
		).bounds(centerX + btnW / 2 + 6, bottomY, btnW, 20).build());
	}

	private void buildGeneralTab(int x, int y, int w) {
		int rowH = 24;
		addToggle(x, y, w, "cursed-eyes.config.mod_enabled", draft.modEnabled, v -> draft.modEnabled = v, null);

		addRenderableWidget(Button.builder(
			Component.translatable("cursed-eyes.config.initial_mode", draft.initialMode.displayName()),
			b -> {
				draft.initialMode = draft.initialMode.toggled();
				rebuildWidgets();
			}
		).bounds(x, y + rowH, w, 20).build());

		addToggle(x, y + rowH * 2, w, "cursed-eyes.config.action_bar", draft.showActionBarMessages, v -> draft.showActionBarMessages = v, null);
		addToggle(x, y + rowH * 3, w, "cursed-eyes.config.use_shaders", draft.useShaderEffects, v -> draft.useShaderEffects = v,
			"cursed-eyes.config.use_shaders.tip");

		labels.add(new SectionLabel(x, y + rowH * 4 + 8,
			Component.translatable("cursed-eyes.config.controls_hint").withStyle(ChatFormatting.AQUA), 0xFFFFFFFF));
		labels.add(new SectionLabel(x, y + rowH * 4 + 22,
			Component.translatable("cursed-eyes.config.command_hint").withStyle(ChatFormatting.GRAY), 0xFFFFFFFF));
	}

	private void buildClosedEyesTab(int x, int y, int w) {
		int maxRows = Math.max(4, (this.height - 120) / 24);
		List<RowBuilder> builders = new ArrayList<>();
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.closed_darkness", 0.0, 1.0, draft.closedDarkness,
			v -> draft.closedDarkness = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.closed_vignette", 0.0, 1.0, draft.closedVignetteStrength,
			v -> draft.closedVignetteStrength = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.perception_range", 3.0, 32.0, draft.perceptionRange,
			v -> draft.perceptionRange = Math.round(v * 2.0) / 2.0, v -> String.format("%.1f bl.", v)));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.silhouette_opacity", 0.1, 1.0, draft.silhouetteOpacity,
			v -> draft.silhouetteOpacity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addRenderableWidget(Button.builder(
			Component.translatable("cursed-eyes.config.silhouette_style", draft.silhouetteStyle.displayName()),
			b -> {
				SilhouetteStyle[] vals = SilhouetteStyle.values();
				draft.silhouetteStyle = vals[(draft.silhouetteStyle.ordinal() + 1) % vals.length];
				rebuildWidgets();
			}
		).bounds(x, ry, w, 20).build()));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.see_through_blocks", draft.seeThroughBlocks,
			v -> draft.seeThroughBlocks = v, "cursed-eyes.config.see_through_blocks.tip"));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.block_sense", draft.blockSenseEnabled,
			v -> draft.blockSenseEnabled = v, null));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.block_sense_range", 1.5, 6.0, draft.blockSenseRange,
			v -> draft.blockSenseRange = Math.round(v * 2.0) / 2.0, v -> String.format("%.1f bl.", v)));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.block_sense_opacity", 0.05, 0.85, draft.blockSenseOpacity,
			v -> draft.blockSenseOpacity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.sound_indicators", draft.soundIndicatorsEnabled,
			v -> draft.soundIndicatorsEnabled = v, "cursed-eyes.config.sound_indicators.tip"));

		renderPagedRows(x, y, w, maxRows, builders);
	}

	private void buildOpenEyesTab(int x, int y, int w) {
		int maxRows = Math.max(4, (this.height - 120) / 24);
		List<RowBuilder> builders = new ArrayList<>();

		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.open_filter_color",
			() -> draft.openFilterColor, c -> draft.openFilterColor = c));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.open_filter_intensity", 0.0, 1.0, draft.openFilterIntensity,
			v -> draft.openFilterIntensity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.open_vignette", 0.0, 1.0, draft.openVignetteIntensity,
			v -> draft.openVignetteIntensity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.red_sky", draft.redSkyEnabled,
			v -> draft.redSkyEnabled = v, null));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.red_sky_intensity", 0.0, 1.0, draft.redSkyIntensity,
			v -> draft.redSkyIntensity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.blur", draft.blurEnabled,
			v -> draft.blurEnabled = v, null));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.blur_strength", 1.0, 5.0, draft.blurStrength,
			v -> draft.blurStrength = (int) Math.round(v), v -> String.valueOf((int) Math.round(v))));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.tremor", draft.tremorEnabled,
			v -> draft.tremorEnabled = v, null));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.tremor_intensity", 0.0, 1.0, draft.tremorIntensity,
			v -> draft.tremorIntensity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.embers", draft.embersEnabled,
			v -> draft.embersEnabled = v, null));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.embers_intensity", 0.0, 1.0, draft.embersIntensity,
			v -> draft.embersIntensity = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.cursed_entities", draft.cursedEntitiesEnabled,
			v -> draft.cursedEntitiesEnabled = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.cursed_entity_tint",
			() -> draft.cursedEntityTintColor, c -> draft.cursedEntityTintColor = c));
		builders.add((ry) -> addSlider(x, ry, w, "cursed-eyes.config.cursed_entity_tint_strength", 0.0, 1.0, draft.cursedEntityTintStrength,
			v -> draft.cursedEntityTintStrength = (float) v, v -> String.format("%.0f%%", v * 100.0)));
		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.cursed_entity_outline", draft.cursedEntityOutlineEnabled,
			v -> draft.cursedEntityOutlineEnabled = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.cursed_entity_outline_color",
			() -> draft.cursedEntityOutlineColor, c -> draft.cursedEntityOutlineColor = c));

		renderPagedRows(x, y, w, maxRows, builders);
	}

	private void buildEntitiesTab(int x, int y, int w) {
		int maxRows = Math.max(4, (this.height - 120) / 24);
		List<RowBuilder> builders = new ArrayList<>();

		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.show_players", draft.showPlayers, v -> draft.showPlayers = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.color_players", () -> draft.playerColor, c -> draft.playerColor = c));

		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.show_passive", draft.showPassive, v -> draft.showPassive = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.color_passive", () -> draft.passiveColor, c -> draft.passiveColor = c));

		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.show_neutral", draft.showNeutral, v -> draft.showNeutral = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.color_neutral", () -> draft.neutralColor, c -> draft.neutralColor = c));

		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.show_hostile", draft.showHostile, v -> draft.showHostile = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.color_hostile", () -> draft.hostileColor, c -> draft.hostileColor = c));

		builders.add((ry) -> addToggle(x, ry, w, "cursed-eyes.config.show_other", draft.showOtherEntities, v -> draft.showOtherEntities = v, null));
		builders.add((ry) -> addColorField(x, ry, w, "cursed-eyes.config.color_other", () -> draft.otherEntityColor, c -> draft.otherEntityColor = c));

		renderPagedRows(x, y, w, maxRows, builders);
	}

	private void buildPlayersTab(int x, int y, int w) {
		labels.add(new SectionLabel(x, y,
			Component.translatable("cursed-eyes.config.players_hint").withStyle(ChatFormatting.GRAY), 0xFFFFFFFF));

		int listStartY = y + 16;
		int maxListRows = Math.max(2, (this.height - 200) / 24);
		int total = draft.playerOverrides.size();
		int totalPages = Math.max(1, (int) Math.ceil(total / (double) maxListRows));
		page = Math.max(0, Math.min(page, totalPages - 1));

		int startIdx = page * maxListRows;
		int endIdx = Math.min(total, startIdx + maxListRows);

		for (int i = startIdx; i < endIdx; i++) {
			int rowIdx = i - startIdx;
			int ry = listStartY + rowIdx * 24;
			PlayerColorEntry entry = draft.playerOverrides.get(i);
			int index = i;

			String idText = !entry.name.isEmpty() ? entry.name : entry.uuid;
			if (!entry.name.isEmpty() && !entry.uuid.isEmpty()) {
				idText = entry.name + " (" + entry.uuid.substring(0, Math.min(8, entry.uuid.length())) + ")";
			}

			swatches.add(new ColorSwatch(x, ry + 2, 16, () -> entry.colorRgb));
			labels.add(new SectionLabel(x + 22, ry + 6, Component.literal(idText), 0xFFFFFFFF));

			int openBtnW = 86;
			int toggleW = 54;
			int removeW = 24;
			int rightEdge = x + w;

			addRenderableWidget(Button.builder(
				Component.translatable(entry.applyInOpenEyes ? "cursed-eyes.config.open_tag_on" : "cursed-eyes.config.open_tag_off"),
				b -> {
					entry.applyInOpenEyes = !entry.applyInOpenEyes;
					rebuildWidgets();
				}
			).bounds(rightEdge - removeW - toggleW - openBtnW - 6, ry, openBtnW, 20)
				.tooltip(Tooltip.create(Component.translatable("cursed-eyes.config.open_tag.tip"))).build());

			addRenderableWidget(Button.builder(
				Component.translatable(entry.enabled ? "cursed-eyes.common.on" : "cursed-eyes.common.off"),
				b -> {
					entry.enabled = !entry.enabled;
					rebuildWidgets();
				}
			).bounds(rightEdge - removeW - toggleW - 3, ry, toggleW, 20).build());

			addRenderableWidget(Button.builder(
				Component.literal("X").withStyle(ChatFormatting.RED),
				b -> {
					draft.playerOverrides.remove(index);
					rebuildWidgets();
				}
			).bounds(rightEdge - removeW, ry, removeW, 20).build());
		}

		if (totalPages > 1) {
			int navY = listStartY + maxListRows * 24 + 2;
			addPageButtons(x, navY, w, totalPages);
		}

		// Add-player form at bottom of panel
		int formY = this.height - 98;
		int uuidW = (int) (w * 0.42);
		int nameW = (int) (w * 0.30);
		int hexW = Math.max(58, w - uuidW - nameW - 10);

		EditBox uuidBox = new EditBox(this.font, x, formY, uuidW, 20, Component.literal("UUID"));
		uuidBox.setMaxLength(36);
		uuidBox.setValue(newPlayerUuid);
		uuidBox.setHint(Component.translatable("cursed-eyes.config.hint_uuid"));
		uuidBox.setResponder(v -> newPlayerUuid = v);
		addRenderableWidget(uuidBox);

		EditBox nameBox = new EditBox(this.font, x + uuidW + 5, formY, nameW, 20, Component.literal("Nome"));
		nameBox.setMaxLength(32);
		nameBox.setValue(newPlayerName);
		nameBox.setHint(Component.translatable("cursed-eyes.config.hint_name"));
		nameBox.setResponder(v -> newPlayerName = v);
		addRenderableWidget(nameBox);

		EditBox hexBox = new EditBox(this.font, x + uuidW + nameW + 10, formY, hexW - 22, 20, Component.literal("#RRGGBB"));
		hexBox.setMaxLength(7);
		hexBox.setValue(newPlayerColorHex);
		hexBox.setResponder(v -> newPlayerColorHex = v);
		addRenderableWidget(hexBox);

		swatches.add(new ColorSwatch(x + w - 18, formY + 2, 16, () -> parseHexOrDefault(newPlayerColorHex, 0xFDE047)));

		addRenderableWidget(Button.builder(
			Component.translatable("cursed-eyes.config.add_player"),
			b -> {
				String u = newPlayerUuid.trim();
				String n = newPlayerName.trim();
				if (u.isEmpty() && n.isEmpty()) {
					statusBanner = Component.translatable("cursed-eyes.config.add_player_error").withStyle(ChatFormatting.RED);
					return;
				}
				int rgb = parseHexOrDefault(newPlayerColorHex, 0xFDE047);
				draft.playerOverrides.add(new PlayerColorEntry(u, n, rgb, true, true));
				newPlayerUuid = "";
				newPlayerName = "";
				statusBanner = Component.translatable("cursed-eyes.config.add_player_ok").withStyle(ChatFormatting.GREEN);
				page = Math.max(0, (draft.playerOverrides.size() - 1) / Math.max(1, maxListRows));
				rebuildWidgets();
			}
		).bounds(x, formY + 24, w, 20).build());
	}

	private void buildAccessibilityTab(int x, int y, int w) {
		int rowH = 24;
		addToggle(x, y, w, "cursed-eyes.config.reduce_motion", draft.reduceMotion, v -> draft.reduceMotion = v,
			"cursed-eyes.config.reduce_motion.tip");
		addToggle(x, y + rowH, w, "cursed-eyes.config.hide_in_menus", draft.hideEffectsInMenus, v -> draft.hideEffectsInMenus = v,
			"cursed-eyes.config.hide_in_menus.tip");
		addToggle(x, y + rowH * 2, w, "cursed-eyes.config.disable_shaders", draft.disableShaders, v -> draft.disableShaders = v,
			"cursed-eyes.config.disable_shaders.tip");

		labels.add(new SectionLabel(x, y + rowH * 3 + 10,
			Component.translatable("cursed-eyes.config.accessibility_note").withStyle(ChatFormatting.GRAY), 0xFFFFFFFF));
	}

	private void renderPagedRows(int x, int y, int w, int maxRows, List<RowBuilder> builders) {
		int total = builders.size();
		int perPage = Math.max(3, total > maxRows ? maxRows - 1 : maxRows);
		int totalPages = Math.max(1, (int) Math.ceil(total / (double) perPage));
		page = Math.max(0, Math.min(page, totalPages - 1));

		int start = page * perPage;
		int end = Math.min(total, start + perPage);
		for (int i = start; i < end; i++) {
			builders.get(i).build(y + (i - start) * 24);
		}
		if (totalPages > 1) {
			addPageButtons(x, y + perPage * 24 + 4, w, totalPages);
		}
	}

	private void addPageButtons(int x, int y, int w, int totalPages) {
		int btnW = 72;
		Button prev = Button.builder(Component.literal("< " + (page + 1) + "/" + totalPages), b -> {
			if (page > 0) {
				page--;
				rebuildWidgets();
			}
		}).bounds(x, y, btnW, 20).build();
		prev.active = page > 0;
		addRenderableWidget(prev);

		Button next = Button.builder(Component.literal((page + 1) + "/" + totalPages + " >"), b -> {
			if (page + 1 < totalPages) {
				page++;
				rebuildWidgets();
			}
		}).bounds(x + w - btnW, y, btnW, 20).build();
		next.active = page + 1 < totalPages;
		addRenderableWidget(next);
	}

	private void addToggle(int x, int y, int w, String key, boolean value, Consumer<Boolean> setter, String tooltipKey) {
		Component stateText = Component.translatable(value ? "cursed-eyes.common.on" : "cursed-eyes.common.off")
			.withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
		Button.Builder builder = Button.builder(
			Component.translatable(key).append(": ").append(stateText),
			b -> {
				setter.accept(!value);
				rebuildWidgets();
			}
		).bounds(x, y, w, 20);
		if (tooltipKey != null) {
			builder.tooltip(Tooltip.create(Component.translatable(tooltipKey)));
		}
		addRenderableWidget(builder.build());
	}

	private void addSlider(int x, int y, int w, String key, double min, double max, double current, DoubleConsumer setter, DoubleFunction<String> formatter) {
		addRenderableWidget(new ConfigSlider(x, y, w, 20, key, min, max, current, setter, formatter));
	}

	private void addColorField(int x, int y, int w, String key, IntSupplier getter, IntConsumer setter) {
		int boxW = 76;
		int labelW = w - boxW - 24;
		labels.add(new SectionLabel(x, y + 6, Component.translatable(key), 0xFFE5E7EB));

		EditBox box = new EditBox(this.font, x + labelW, y, boxW, 20, Component.translatable(key));
		box.setMaxLength(7);
		box.setValue(String.format("#%06X", getter.getAsInt() & 0xFFFFFF));
		box.setResponder(text -> {
			Integer parsed = tryParseHex(text);
			if (parsed != null) {
				setter.accept(parsed);
				box.setTextColor(0xFFFFFFFF);
			} else {
				box.setTextColor(0xFFFF6666);
			}
		});
		addRenderableWidget(box);
		swatches.add(new ColorSwatch(x + w - 18, y + 2, 16, getter));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

		for (SectionLabel lbl : labels) {
			graphics.text(this.font, lbl.text(), lbl.x(), lbl.y(), lbl.color());
		}

		for (ColorSwatch swatch : swatches) {
			int rgb = swatch.colorSupplier().getAsInt() & 0xFFFFFF;
			graphics.fill(swatch.x() - 1, swatch.y() - 1, swatch.x() + swatch.size() + 1, swatch.y() + swatch.size() + 1, 0xFFCBD5E1);
			graphics.fill(swatch.x(), swatch.y(), swatch.x() + swatch.size(), swatch.y() + swatch.size(), 0xFF000000 | rgb);
		}

		if (!statusBanner.getString().isEmpty()) {
			graphics.centeredText(this.font, statusBanner, this.width / 2, this.height - 44, 0xFFFFFFFF);
		}
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(parent);
		}
	}

	private static Integer tryParseHex(String raw) {
		if (raw == null) return null;
		String clean = raw.trim();
		if (clean.startsWith("#")) clean = clean.substring(1);
		if (clean.length() != 6) return null;
		try {
			return Integer.parseInt(clean, 16) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static int parseHexOrDefault(String raw, int fallback) {
		Integer parsed = tryParseHex(raw);
		return parsed != null ? parsed : fallback;
	}

	@FunctionalInterface
	private interface RowBuilder {
		void build(int y);
	}

	private static final class ConfigSlider extends AbstractSliderButton {
		private final String translationKey;
		private final double min;
		private final double max;
		private final DoubleConsumer setter;
		private final DoubleFunction<String> formatter;

		ConfigSlider(int x, int y, int width, int height, String translationKey, double min, double max, double current,
					 DoubleConsumer setter, DoubleFunction<String> formatter) {
			super(x, y, width, height, Component.empty(), clampNorm(current, min, max));
			this.translationKey = translationKey;
			this.min = min;
			this.max = max;
			this.setter = setter;
			this.formatter = formatter;
			updateMessage();
		}

		private static double clampNorm(double val, double min, double max) {
			if (max <= min) return 0.0;
			return Math.max(0.0, Math.min(1.0, (val - min) / (max - min)));
		}

		@Override
		protected void updateMessage() {
			double actual = min + this.value * (max - min);
			setMessage(Component.translatable(translationKey).append(": " + formatter.apply(actual)));
		}

		@Override
		protected void applyValue() {
			double actual = min + this.value * (max - min);
			setter.accept(actual);
		}
	}
}
