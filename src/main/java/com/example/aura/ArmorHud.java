package com.example.aura;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Armor durability (icon + percent) to the right of the hotbar. */
public final class ArmorHud {

	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private ArmorHud() {
	}

	public static void render(GuiGraphics g) {
		if (!AuraClient.armorHud) return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isSpectator()) return;

		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		int x = w / 2 + 122;
		// bottom piece (boots) at hotbar level, the rest stacked above it
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = p.getItemBySlot(SLOTS[i]);
			if (stack.isEmpty()) continue;
			int y = h - 22 + (i - 3) * 17;
			g.renderItem(stack, x, y);
			if (stack.isDamageableItem()) {
				int max = stack.getMaxDamage();
				int left = max - stack.getDamageValue();
				int percent = Math.max(0, Math.min(100, Math.round(left * 100.0f / max)));
				int color = 0xFF000000 | stack.getBarColor();
				g.drawString(mc.font, percent + "%", x + 19, y + 4, color);
			}
		}
	}

	/** Target info: name and a health bar under the crosshair while the aura has a target. */
	public static void renderTarget(GuiGraphics g, net.minecraft.client.player.AbstractClientPlayer t) {
		if (!AuraClient.targetHud || t == null || !t.isAlive()) return;
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		int x = w / 2 + 24;
		int y = h / 2 + 18;
		int pw = 124;
		float hp = Math.max(0.0f, t.getHealth());
		float max = Math.max(1.0f, t.getMaxHealth());
		float ratio = Math.min(1.0f, hp / max);

		g.fill(x - 1, y - 1, x + pw + 1, y + 31, 0xFF3B2A7A);
		g.fill(x, y, x + pw, y + 30, 0xE00B0B1E);
		g.drawString(mc.font, mc.font.plainSubstrByWidth(t.getName().getString(), pw - 10), x + 5, y + 4, 0xFFFFFFFF);
		g.fill(x + 5, y + 16, x + pw - 5, y + 22, 0xFF2A2945);
		int color = 0xFF000000 | ((int) (255 * (1.0f - ratio)) << 16) | ((int) (200 * ratio + 40) << 8) | 0x30;
		g.fill(x + 5, y + 16, x + 5 + (int) ((pw - 10) * ratio), y + 22, color);
		g.drawString(mc.font, String.format("%.1f / %.0f", hp, max), x + 5, y + 22 - 0 + 1, 0xFFA9A7CC);
	}

	/**
	 * Projects a world position to the screen using our own view angles (first person only).
	 * Returns {screenX, screenY, depth}; depth < 0 means the point is behind us (x / y are then mirrored,
	 * so they still point in the right direction).
	 */
	private static double[] project(Minecraft mc, LocalPlayer me, net.minecraft.world.phys.Vec3 pos, float partial) {
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		net.minecraft.world.phys.Vec3 eye = me.getEyePosition(partial);
		double yaw = Math.toRadians(me.getViewYRot(partial));
		double pitch = Math.toRadians(me.getViewXRot(partial));
		double hx = -Math.sin(yaw), hz = Math.cos(yaw);
		double fx = hx * Math.cos(pitch), fy = -Math.sin(pitch), fz = hz * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double ux = hx * Math.sin(pitch), uy = Math.cos(pitch), uz = hz * Math.sin(pitch);
		double tanHalf = Math.tan(Math.toRadians(mc.options.fov().get() * curFovMod) / 2.0);
		double aspect = w / (double) h;

		double dx = pos.x - eye.x, dy = pos.y - eye.y, dz = pos.z - eye.z;
		double z = dx * fx + dy * fy + dz * fz;
		double x = dx * rx + dz * rz;
		double y = dx * ux + dy * uy + dz * uz;
		double zz = Math.max(Math.abs(z), 0.3);
		double sx = w / 2.0 + (x / zz) / (tanHalf * aspect) * (w / 2.0) * (z < 0 ? -1 : 1);
		double sy = h / 2.0 - (y / zz) / tanHalf * (h / 2.0) * (z < 0 ? -1 : 1);
		return new double[] {sx, sy, z};
	}

	private static double curFovMod = 1.0;
	private static float fovOld = 1.0f, fovNow = 1.0f;
	private static int fovTick = -1;

	/** The FOV the game really uses: sprinting / speed effects widen it (same formula as vanilla). */
	private static void updateFov(Minecraft mc, LocalPlayer me, float partial) {
		if (me.tickCount != fovTick) {
			fovTick = me.tickCount;
			float walk = me.getAbilities().getWalkingSpeed();
			float f = 1.0f;
			if (me.getAbilities().flying) f *= 1.1f;
			double speed = me.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
			if (walk == 0.0f || Float.isNaN(walk) || Float.isInfinite(walk)) {
				f = 1.0f;
			} else {
				f *= (float) ((speed / walk + 1.0) / 2.0);
			}
			float eff = mc.options.fovEffectScale().get().floatValue();
			f = net.minecraft.util.Mth.lerp(eff, 1.0f, f);
			fovOld = fovNow;
			fovNow += (f - fovNow) * 0.5f;
		}
		curFovMod = net.minecraft.util.Mth.lerp(partial, fovOld, fovNow);
	}

	/** Pixel heart: 7 x 6. */
	private static final String[] HEART = {
			".XX.XX.",
			"XXXXXXX",
			"XXXXXXX",
			".XXXXX.",
			"..XXX..",
			"...X..."};

	/** mode: 0 = empty, 1 = half, 2 = full */
	private static void heart(GuiGraphics g, int x, int y, int mode) {
		for (int row = 0; row < HEART.length; row++) {
			for (int col = 0; col < 7; col++) {
				if (HEART[row].charAt(col) != 'X') continue;
				int c;
				if (mode == 2 || (mode == 1 && col < 4)) {
					c = 0xFFE5262B;
				} else {
					c = 0xFF3A2A3F;
				}
				g.fill(x + col, y + row, x + col + 1, y + row + 1, c);
			}
		}
	}

	/** Hearts above every other player: the filled part of 10 hearts follows his health. */
	public static void renderHpBars(GuiGraphics g, float partial) {
		if (!AuraClient.hpBars) return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer me = mc.player;
		if (me == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()) return;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();

		for (net.minecraft.client.player.AbstractClientPlayer o : mc.level.players()) {
			if (o == me || !o.isAlive() || o.isSpectator()) continue;
			net.minecraft.world.phys.Vec3 pos = o.getPosition(partial);
			if (pos.distanceToSqr(me.position()) > 64.0 * 64.0) continue;
			if (!me.hasLineOfSight(o)) continue; // not through walls
			double[] sp = project(mc, me, new net.minecraft.world.phys.Vec3(pos.x, pos.y + o.getBbHeight() + 0.35, pos.z), partial);
			if (sp[2] < 0.3) continue; // behind us
			int sx = (int) sp[0];
			int sy = (int) sp[1];
			if (sx < -90 || sx > w + 90 || sy < -20 || sy > h + 20) continue;

			float ratio = Math.min(1.0f, Math.max(0.0f, o.getHealth() / Math.max(1.0f, o.getMaxHealth())));
			float filled = ratio * 10.0f;
			int x0 = sx - 40; // 10 hearts x 8 px
			for (int i = 0; i < 10; i++) {
				int mode = i + 1 <= filled + 0.01f ? 2 : (i + 0.5f <= filled ? 1 : 0);
				heart(g, x0 + i * 8, sy, mode);
			}
		}
	}

	/** Thin lines from our head (the centre of the screen) to every other player. */
	public static void renderRadar(GuiGraphics g, float partial) {
		if (!AuraClient.radar) return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer me = mc.player;
		if (me == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()) return;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		updateFov(mc, me, partial);
		// the threads start at the top edge of the screen, in the middle
		double cx = w / 2.0;
		double cy = 0.0;

		for (net.minecraft.client.player.AbstractClientPlayer o : mc.level.players()) {
			if (o == me || !o.isAlive() || o.isSpectator()) continue;
			net.minecraft.world.phys.Vec3 pos = o.getPosition(partial);
			if (pos.distanceToSqr(me.position()) > 128.0 * 128.0) continue;
			double[] sp = project(mc, me, new net.minecraft.world.phys.Vec3(pos.x, pos.y + o.getBbHeight() * 0.5, pos.z), partial);
			double dx = sp[0] - cx;
			double dy = sp[1] - cy;
			double len = Math.sqrt(dx * dx + dy * dy);
			if (len < 6.0) continue;
			if (sp[2] < 0.0) continue; // behind us: no line
			// a player behind us or far outside the screen: the line stops at the edge
			int steps = (int) Math.min(len, Math.hypot(w, h));
			for (int i = 3; i < steps; i++) {
				int px = (int) (cx + dx / len * i);
				int py = (int) (cy + dy / len * i);
				if (px < 0 || py < 0 || px >= w || py >= h) break;
				g.fill(px, py, px + 1, py + 1, 0xB0A78BFA);
			}
		}
	}

	/** FPS, ping and coordinates in the top left corner. */
	public static void renderInfo(GuiGraphics g) {
		if (!AuraClient.infoHud) return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer me = mc.player;
		if (me == null || mc.options.hideGui) return;
		int ping = 0;
		if (mc.getConnection() != null) {
			net.minecraft.client.multiplayer.PlayerInfo pi = mc.getConnection().getPlayerInfo(me.getUUID());
			if (pi != null) ping = pi.getLatency();
		}
		String[] lines = {
				"FPS: " + mc.getFps(),
				"Пинг: " + ping + " мс",
				String.format("XYZ: %.0f %.0f %.0f", me.getX(), me.getY(), me.getZ())};
		int wmax = 0;
		for (String l : lines) wmax = Math.max(wmax, mc.font.width(l));
		g.fill(3, 3, 3 + wmax + 8, 3 + lines.length * 11 + 4, 0x88120A24);
		g.fill(3, 3, 5, 3 + lines.length * 11 + 4, 0xFFA78BFA);
		for (int i = 0; i < lines.length; i++) g.drawString(mc.font, lines[i], 9, 6 + i * 11, 0xFFE9D5FF, false);
	}

	/** Hit combo under the crosshair. */
	public static void renderCombo(GuiGraphics g) {
		if (!AuraClient.comboHud) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || VisualFx.combo <= 0) return;
		if (mc.level.getGameTime() - VisualFx.comboTime > 60) return;
		String t = "Попаданий: " + VisualFx.combo;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		g.drawString(mc.font, t, w / 2 - mc.font.width(t) / 2, h / 2 + 14, 0xFFFFD166, true);
	}

	/** List of enabled modules in the top right corner. */
	public static void renderModules(GuiGraphics g) {
		if (!AuraClient.moduleList) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		java.util.List<String> names = new java.util.ArrayList<>();
		if (AuraClient.killAura) names.add("Килаура");
		if (AuraClient.killAura && AuraClient.autoShield) names.add("Авто-щит");
		if (AuraClient.chase) names.add("Погоня");
		if (AuraClient.autoAxe) names.add("Авто-топор");
		if (AuraClient.autoTotem) names.add("Авто-тотем");
		if (AuraClient.autoGapple) names.add("Авто-яблоко");
		if (AuraClient.antiMiss) names.add("Анти-мисс");
		if (AuraClient.bigHitbox) names.add("Хитбокс");
		if (AuraClient.triggerBot) names.add("Триггербот");
		if (AuraClient.backstep) names.add("Отскок");
		if (AuraClient.nightVision) names.add("Ночное зрение");
		names.sort((a, b) -> mc.font.width(b) - mc.font.width(a));
		int w = mc.getWindow().getGuiScaledWidth();
		int y = 4;
		for (String n : names) {
			int tw = mc.font.width(n);
			g.fill(w - tw - 8, y - 1, w - 2, y + 10, 0x900B0B1E);
			g.fill(w - 3, y - 1, w - 2, y + 10, 0xFF8B5CF6);
			g.drawString(mc.font, n, w - tw - 6, y + 1, 0xFFC4B5FD);
			y += 11;
		}
	}
}
