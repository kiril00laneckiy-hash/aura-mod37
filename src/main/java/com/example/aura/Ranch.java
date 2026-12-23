package com.example.aura;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Singleplayer only, mobs only: teleport around the target in a circle, check, attack, next point. */
public final class Ranch {
	private Ranch() {}

	public static boolean enabled = false;
	private static final int POINTS = 8;
	private static final double RADIUS = 2.5;
	private static Mob target;
	private static int point = 0;
	private static int timer = 0;

	/** Returns true while Ranch controls the player. */
	public static boolean tick(Minecraft mc) {
		if (!enabled) {
			target = null;
			return false;
		}
		if (mc.screen != null) return false;
		if (!mc.hasSingleplayerServer()) {
			stop(mc, "Ranch працює тільки в одиночній грі");
			return false;
		}
		LocalPlayer p = mc.player;
		if (target == null) {
			target = nearest(mc);
			if (target == null) {
				stop(mc, "Поруч немає мобів");
				return false;
			}
			timer = 0;
		}
		if (!target.isAlive() || target.isRemoved() || p.distanceTo(target) > 16.0f) {
			stop(mc, "Ranch: готово");
			return false;
		}

		// step 1: move to the next free point of the circle
		if (timer == 0) {
			for (int i = 0; i < POINTS; i++) {
				point = (point + 1) % POINTS;
				double a = point * Math.PI * 2.0 / POINTS;
				Vec3 to = new Vec3(target.getX() + Math.cos(a) * RADIUS, target.getY(), target.getZ() + Math.sin(a) * RADIUS);
				var box = p.getBoundingBox().move(to.subtract(p.position()));
				// free space and something to stand on
				if (mc.level.noCollision(p, box) && !mc.level.noCollision(p, box.move(0.0, -1.0, 0.0))) {
					p.setPos(to.x, to.y, to.z);
					p.setDeltaMovement(Vec3.ZERO);
					break;
				}
			}
		}

		// look at the target
		Vec3 d = target.getBoundingBox().getCenter().subtract(p.getEyePosition());
		p.setYRot((float) (Mth.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0f);
		p.setXRot((float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI));

		// step 2: a few ticks later check and attack, then go to the next point
		if (++timer >= 4) {
			if (p.getAttackStrengthScale(0.5f) >= 1.0f
					&& Math.sqrt(target.getBoundingBox().distanceToSqr(p.getEyePosition())) <= p.entityInteractionRange() - 0.1
					&& p.hasLineOfSight(target)) {
				mc.gameMode.attack(p, target);
				p.swing(InteractionHand.MAIN_HAND);
			}
			timer = 0;
		}
		return true;
	}

	private static void stop(Minecraft mc, String s) {
		enabled = false;
		target = null;
		mc.player.displayClientMessage(Component.literal(s), true);
	}

	private static Mob nearest(Minecraft mc) {
		Mob best = null;
		double bestDist = 8.0;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof Mob m && m.isAlive() && mc.player.distanceTo(m) <= bestDist) {
				bestDist = mc.player.distanceTo(m);
				best = m;
			}
		}
		return best;
	}
}
