package com.example.aura;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Hold the bound key: wind charge under the feet + jump, smash with the mace, repeat until the target dies. */
public final class AutoMace {
	private AutoMace() {}

	private static boolean active = false;
	private static boolean finished = false; // target killed: wait until the key is released
	private static AbstractClientPlayer target;
	private static int prevSlot;
	private static int launchStep = 0; // 1 = jump pressed, throw on the next tick
	private static int launchCd = 0;
	private static int hitCd = 0;

	public static AbstractClientPlayer target() {
		return target;
	}

	/** Returns true while auto mace controls the player. */
	public static boolean tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (mc.screen != null || !Tools.down(Tools.maceKey)) {
			stop(mc);
			finished = false;
			return false;
		}
		if (finished) return false;

		if (!active) {
			if (slot(p, Items.MACE) < 0 || slot(p, Items.WIND_CHARGE) < 0) {
				return fail(mc, "Нужны булава и заряд ветра в хотбаре");
			}
			target = nearest(mc);
			if (target == null) return fail(mc, "Нет игрока рядом");
			prevSlot = p.getInventory().getSelectedSlot();
			p.getInventory().setSelectedSlot(slot(p, Items.MACE));
			active = true;
			launchStep = 0;
			launchCd = 0;
			hitCd = 0;
		}

		if (!target.isAlive() || target.isRemoved() || p.distanceTo(target) > 40.0f) {
			stop(mc);
			finished = true;
			return false;
		}
		int mace = slot(p, Items.MACE);
		if (mace < 0) {
			stop(mc);
			finished = true;
			return false;
		}
		if (launchCd > 0) launchCd--;
		if (hitCd > 0) hitCd--;

		Vec3 to = target.getBoundingBox().getCenter().subtract(p.getEyePosition());
		double flat = Math.sqrt(to.x * to.x + to.z * to.z);
		p.setYRot(p.getYRot() + Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0f - p.getYRot()));
		p.setXRot((float) -(Mth.atan2(to.y, flat) * 180.0 / Math.PI));
		// steer to the target (on the ground too, if it is far)
		mc.options.keyUp.setDown(flat > 1.2);
		mc.options.keyJump.setDown(false);

		if (launchStep == 1) {
			int charge = slot(p, Items.WIND_CHARGE);
			if (charge >= 0) {
				float pitch = p.getXRot();
				p.setXRot(90.0f);
				p.getInventory().setSelectedSlot(charge);
				mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
				p.swing(InteractionHand.MAIN_HAND);
				p.getInventory().setSelectedSlot(mace);
				p.setXRot(pitch);
			}
			launchStep = 0;
			launchCd = 20;
			return true;
		}

		p.getInventory().setSelectedSlot(mace);
		if (p.onGround()) {
			if (launchCd <= 0 && flat <= 5.0) {
				if (slot(p, Items.WIND_CHARGE) < 0) {
					stop(mc);
					finished = true;
					return fail(mc, "Заряды ветра закончились");
				}
				mc.options.keyJump.setDown(true);
				launchStep = 1;
			}
		} else if (hitCd <= 0 && p.getDeltaMovement().y < 0.0 && p.fallDistance > 1.5
				&& Math.sqrt(target.getBoundingBox().distanceToSqr(p.getEyePosition())) <= p.entityInteractionRange() - 0.1) {
			// falling and in reach: smash (Wind Burst throws us up again)
			mc.gameMode.attack(p, target);
			p.swing(InteractionHand.MAIN_HAND);
			VisualFx.hit(mc.level, target);
			hitCd = 8;
		}
		return true;
	}

	private static void stop(Minecraft mc) {
		if (!active) return;
		active = false;
		target = null;
		mc.options.keyUp.setDown(false);
		mc.options.keyJump.setDown(false);
		if (mc.player != null) mc.player.getInventory().setSelectedSlot(prevSlot);
	}

	private static boolean fail(Minecraft mc, String s) {
		finished = true;
		mc.player.displayClientMessage(Component.literal(s), true);
		return false;
	}

	private static AbstractClientPlayer nearest(Minecraft mc) {
		AbstractClientPlayer best = null;
		double bestDist = AuraClient.followRange;
		for (AbstractClientPlayer o : mc.level.players()) {
			if (o == mc.player || !o.isAlive() || o.isSpectator()) continue;
			double d = mc.player.distanceTo(o);
			if (d <= bestDist) {
				bestDist = d;
				best = o;
			}
		}
		return best;
	}

	private static int slot(LocalPlayer p, Item item) {
		for (int i = 0; i < 9; i++) {
			if (p.getInventory().getItem(i).is(item)) return i;
		}
		return -1;
	}
}
