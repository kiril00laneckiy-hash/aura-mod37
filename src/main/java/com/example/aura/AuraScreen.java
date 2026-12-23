package com.example.aura;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Starry-sky menu in the style of Pulse Visual: dark panel, category tabs, module rows with switches. */
public class AuraScreen extends Screen {

	private static final int PW = 480;
	private static final int PH = 236;
	private static final int SIDE = 92;
	private static final int ROW = 26;
	private static final int GAP = 4;
	private static final int ACCENT = 0xFF8B5CF6;
	private static final String[] TABS = {"Бой", "Ещё", "Визуал", "Мир", "Утилиты"};

	private interface BoolGet { boolean get(); }
	private interface Act { void run(); }
	private interface StrGet { String get(); }

	private static final class Row {
		final String name;
		final String desc;
		final BoolGet state; // null for value rows
		final StrGet value;
		final Act click;

		Row(String name, String desc, BoolGet state, StrGet value, Act click) {
			this.name = name;
			this.desc = desc;
			this.state = state;
			this.value = value;
			this.click = click;
		}
	}

	private static int tab = 0;
	private int px, py;
	private final float[] starX = new float[150];
	private final float[] starY = new float[150];
	private final float[] starPhase = new float[150];
	private final int[] starSize = new int[150];

	public AuraScreen() {
		super(Component.literal("Aura Mod 6"));
		Random rnd = new Random(7);
		for (int i = 0; i < starX.length; i++) {
			starX[i] = rnd.nextFloat();
			starY[i] = rnd.nextFloat();
			starPhase[i] = rnd.nextFloat() * 6.28f;
			starSize[i] = rnd.nextInt(5) == 0 ? 2 : 1;
		}
	}

	private static Row t(String name, String desc, BoolGet get, Act toggle) {
		return new Row(name, desc, get, null, toggle);
	}

	private List<Row> rows() {
		List<Row> l = new ArrayList<>();
		if (tab == 0) {
			l.add(t("Килаура", "Бьёт и наводится (R)", () -> AuraClient.killAura, () -> AuraClient.killAura = !AuraClient.killAura));
			l.add(t("Погоня", "W: зигзагом к цели", () -> AuraClient.chase, () -> AuraClient.chase = !AuraClient.chase));
			l.add(t("Авто-щит", "Вместе с килаурой", () -> AuraClient.autoShield, () -> AuraClient.autoShield = !AuraClient.autoShield));
			l.add(t("Авто-топор", "Сбивает щит врага", () -> AuraClient.autoAxe, () -> AuraClient.autoAxe = !AuraClient.autoAxe));
			l.add(t("Авто-тотем", "Тотем при HP < 3 сердец", () -> AuraClient.autoTotem, () -> AuraClient.autoTotem = !AuraClient.autoTotem));
			l.add(t("Авто-яблоко", "Яблоко при HP <= 4", () -> AuraClient.autoGapple, () -> AuraClient.autoGapple = !AuraClient.autoGapple));
			l.add(new Row("Дистанция", "Нажми, чтобы менять",
					null, () -> String.valueOf(AuraClient.range), () -> {
						AuraClient.range += 0.5;
						if (AuraClient.range > 6.0) AuraClient.range = 3.0;
					}));
			l.add(t("Ranch", "Мобы, одиночная игра", () -> Ranch.enabled, () -> Ranch.enabled = !Ranch.enabled));
		} else if (tab == 1) {
			l.add(t("Отскок", "Шаг назад после удара", () -> AuraClient.backstep, () -> AuraClient.backstep = !AuraClient.backstep));
			l.add(t("Триггербот", "Бьёт под прицелом", () -> AuraClient.triggerBot, () -> AuraClient.triggerBot = !AuraClient.triggerBot));
			l.add(t("Анти-мисс", "Клик мимо тоже бьёт", () -> AuraClient.antiMiss, () -> AuraClient.antiMiss = !AuraClient.antiMiss));
			l.add(t("Большой хитбокс", "Попадание мимо скина", () -> AuraClient.bigHitbox, () -> AuraClient.bigHitbox = !AuraClient.bigHitbox));
			l.add(new Row("Размер хитбокса", "Во сколько раз шире",
					null, () -> "x" + Math.round((0.6f + 2f * AuraClient.hitboxMargin) / 0.6f), () -> {
						AuraClient.hitboxMargin += 0.6f;
						if (AuraClient.hitboxMargin > 3.1f) AuraClient.hitboxMargin = 0.6f;
					}));
		} else if (tab == 2) {
			l.add(t("Подсветка", "Свечение сквозь стены", () -> AuraClient.highlight, () -> AuraClient.highlight = !AuraClient.highlight));
			l.add(t("Меч", "Меньше, ниже, удар вперёд", () -> AuraClient.swordTweak, () -> AuraClient.swordTweak = !AuraClient.swordTweak));
			l.add(t("Щит и огонь ниже", "Не закрывают экран", () -> AuraClient.handsTweak, () -> AuraClient.handsTweak = !AuraClient.handsTweak));
			l.add(t("Прочность брони", "Справа от хотбара", () -> AuraClient.armorHud, () -> AuraClient.armorHud = !AuraClient.armorHud));
			l.add(t("Инфо о цели", "Имя и здоровье", () -> AuraClient.targetHud, () -> AuraClient.targetHud = !AuraClient.targetHud));
			l.add(t("Эффект удара", "Искры на цели", () -> AuraClient.hitFx, () -> AuraClient.hitFx = !AuraClient.hitFx));
			l.add(t("Линии к игрокам", "Нити сверху экрана", () -> AuraClient.radar, () -> AuraClient.radar = !AuraClient.radar));
			l.add(t("Инфо-панель", "FPS, пинг, координаты", () -> AuraClient.infoHud, () -> AuraClient.infoHud = !AuraClient.infoHud));
			l.add(t("Счётчик попаданий", "Реально попавшие удары", () -> AuraClient.comboHud, () -> AuraClient.comboHud = !AuraClient.comboHud));
			l.add(t("Список модулей", "Справа вверху", () -> AuraClient.moduleList, () -> AuraClient.moduleList = !AuraClient.moduleList));
		} else if (tab == 3) {
			l.add(t("Фиолетовое небо", "Луна, звёзды, без облаков", () -> AuraClient.nightSky, () -> AuraClient.nightSky = !AuraClient.nightSky));
			l.add(t("Туман", "Мягкий туман вдали", () -> AuraClient.fog, () -> AuraClient.fog = !AuraClient.fog));
			l.add(t("Звездопад", "Падающие звёзды", () -> AuraClient.stars, () -> AuraClient.stars = !AuraClient.stars));
			l.add(t("Ночное зрение", "Светло везде", () -> AuraClient.nightVision, () -> AuraClient.nightVision = !AuraClient.nightVision));
			l.add(t("Шлейф", "Фиолетовый след", () -> AuraClient.trail, () -> AuraClient.trail = !AuraClient.trail));
			l.add(t("Крылья", "Чёрно-фиолетовые", () -> AuraClient.wings, () -> AuraClient.wings = !AuraClient.wings));
			l.add(new Row("Тип крыльев", "Нажми, чтобы выбрать",
					null, () -> VisualFx.WING_NAMES[Math.floorMod(AuraClient.wingStyle, VisualFx.WING_NAMES.length)],
					() -> AuraClient.wingStyle = (AuraClient.wingStyle + 1) % VisualFx.WING_NAMES.length));
		} else {
			l.add(new Row("Авто-кристалл", "Держи клавишу: спам",
					null, () -> bindText(1), () -> Tools.armListen(1)));
			l.add(new Row("Пополнить зелья", "В хотбар за 3 тика",
					null, () -> bindText(2), () -> Tools.armListen(2)));
			l.add(new Row("Бросок зелий", "Сила и скорость под ноги",
					null, () -> bindText(3), () -> Tools.armListen(3)));
			l.add(new Row("Авто-булава", "Держи клавишу",
					null, () -> bindText(4), () -> Tools.armListen(4)));
		}
		return l;
	}

	private static String bindText(int which) {
		if (Tools.listening == which) return "нажми клавишу...";
		int k = which == 1 ? Tools.crystalKey : which == 2 ? Tools.refillKey : which == 3 ? Tools.throwKey : Tools.maceKey;
		return Tools.keyName(k);
	}

	@Override
	protected void init() {
		px = (this.width - PW) / 2;
		py = (this.height - PH) / 2;

		// invisible buttons: they only catch clicks, everything is drawn in render()
		for (int i = 0; i < TABS.length; i++) {
			final int idx = i;
			Button b = Button.builder(Component.empty(), x -> {
				tab = idx;
				this.rebuildWidgets();
			}).bounds(px + 8, py + 52 + i * 26, SIDE - 16, 24).build();
			b.setAlpha(0.0f);
			this.addRenderableWidget(b);
		}

		int rw = (PW - SIDE - 28 - 8) / 2;
		int idx = 0;
		for (Row row : rows()) {
			int cx = px + SIDE + 14 + (idx % 2) * (rw + 8);
			int cy = py + 40 + (idx / 2) * (ROW + GAP);
			Button b = Button.builder(Component.empty(), x -> row.click.run())
					.bounds(cx, cy, rw, ROW).build();
			b.setAlpha(0.0f);
			this.addRenderableWidget(b);
			idx++;
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		Tools.pollListen();
		super.render(g, mx, my, partial);
		long t = System.currentTimeMillis();

		// ---- starry sky ----
		g.fillGradient(0, 0, this.width, this.height, 0xEE04061A, 0xEE1C0B3E);
		for (int i = 0; i < starX.length; i++) {
			double tw = 0.5 + 0.5 * Math.sin(t / 600.0 + starPhase[i]);
			int a = (int) (70 + 185 * tw);
			int sx = (int) (starX[i] * this.width);
			int sy = (int) (starY[i] * this.height);
			g.fill(sx, sy, sx + starSize[i], sy + starSize[i], (a << 24) | 0xFFFFFF);
		}
		// shooting star
		float q = (t % 6000L) / 6000.0f / 0.2f;
		if (q < 1.0f) {
			float hx = this.width * (0.1f + 0.7f * q);
			float hy = this.height * (0.05f + 0.35f * q);
			for (int i = 0; i < 12; i++) {
				int a = 230 - i * 19;
				int xx = (int) (hx - i * 4);
				int yy = (int) (hy - i * 2);
				g.fill(xx, yy, xx + 2, yy + 2, (Math.max(a, 0) << 24) | 0xCFC4FF);
			}
		}

		// ---- panel ----
		g.fill(px - 1, py - 1, px + PW + 1, py + PH + 1, 0xFF3B2A7A);
		g.fill(px, py, px + PW, py + PH, 0xF20B0B1E);
		g.fill(px, py, px + SIDE, py + PH, 0xF2100F28);
		g.fill(px + SIDE, py, px + SIDE + 1, py + PH, 0xFF241F4D);

		g.drawString(this.font, "AURA", px + 14, py + 14, ACCENT);
		g.drawString(this.font, "Mod 6", px + 14, py + 26, 0xFF8A88B0);

		for (int i = 0; i < TABS.length; i++) {
			int ty = py + 52 + i * 26;
			boolean sel = i == tab;
			boolean hov = mx >= px + 8 && mx < px + SIDE - 8 && my >= ty && my < ty + 24;
			if (sel || hov) {
				g.fill(px + 8, ty, px + SIDE - 8, ty + 24, sel ? 0xFF241F4D : 0xFF1A1838);
			}
			if (sel) g.fill(px + 8, ty, px + 10, ty + 24, ACCENT);
			g.drawString(this.font, TABS[i], px + 20, ty + 8, sel ? 0xFFFFFFFF : 0xFFA9A7CC);
		}

		// ---- module rows ----
		int rx0 = px + SIDE + 14;
		int rw = (PW - SIDE - 28 - 8) / 2;
		g.drawString(this.font, TABS[tab], rx0, py + 16, 0xFFFFFFFF);
		int idx = 0;
		for (Row row : rows()) {
			int rx = rx0 + (idx % 2) * (rw + 8);
			int y = py + 40 + (idx / 2) * (ROW + GAP);
			idx++;
			boolean hov = mx >= rx && mx < rx + rw && my >= y && my < y + ROW;
			boolean on = row.state != null && row.state.get();
			g.fill(rx, y, rx + rw, y + ROW, hov ? 0xFF1D1B40 : 0xFF141330);
			if (on) g.fill(rx, y, rx + 2, y + ROW, ACCENT);
			g.drawString(this.font, this.font.plainSubstrByWidth(row.name, rw - 58), rx + 10, y + 3, 0xFFFFFFFF);
			g.drawString(this.font, this.font.plainSubstrByWidth(row.desc, rw - 58), rx + 10, y + 14, 0xFF8A88B0);

			if (row.state != null) {
				int sx = rx + rw - 38;
				int sy = y + 7;
				g.fill(sx, sy, sx + 28, sy + 12, on ? ACCENT : 0xFF3A3956);
				int kx = on ? sx + 17 : sx + 1;
				g.fill(kx, sy + 1, kx + 10, sy + 11, 0xFFFFFFFF);
			} else if (row.value != null) {
				String v = row.value.get();
				g.drawString(this.font, v, rx + rw - 12 - this.font.width(v), y + 9, 0xFFC4B5FD);
			}
		}

		g.drawString(this.font, "Right Shift — меню   |   R — килаура", rx0, py + PH - 14, 0xFF6C6A94);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
