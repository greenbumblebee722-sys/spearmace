package com.example.spearmace;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A real vanilla mace, plus two right-click abilities:
 *  - Right-click: dash forward.
 *  - Sneak + right-click: launch straight up (then fall and smash).
 */
public class SpearMaceItem extends MaceItem {
	private static final int DASH_COOLDOWN_TICKS = 40;   // 2 seconds
	private static final int LAUNCH_COOLDOWN_TICKS = 60; // 3 seconds

	private static final Map<UUID, Long> READY_AT = new HashMap<>();

	public SpearMaceItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (!(user instanceof ServerPlayerEntity player)) {
			return ActionResult.SUCCESS;
		}

		long now = world.getTime();
		long readyAt = READY_AT.getOrDefault(player.getUuid(), 0L);
		if (now < readyAt) {
			double secs = (readyAt - now) / 20.0;
			player.sendMessage(Text.literal(String.format("Ready in %.1fs", secs)), true);
			return ActionResult.FAIL;
		}

		if (player.isSneaking()) {
			// Launch up
			player.setVelocity(player.getVelocity().x * 0.3, 1.25, player.getVelocity().z * 0.3);
			READY_AT.put(player.getUuid(), now + LAUNCH_COOLDOWN_TICKS);
			player.sendMessage(Text.literal("LAUNCH!"), true);
		} else {
			// Dash forward along where you're looking (flattened a bit so it stays a dash)
			Vec3d look = player.getRotationVec(1.0F);
			Vec3d flat = new Vec3d(look.x, Math.max(look.y * 0.4, 0.0) + 0.15, look.z).normalize();
			player.setVelocity(flat.x * 1.7, flat.y * 1.7, flat.z * 1.7);
			READY_AT.put(player.getUuid(), now + DASH_COOLDOWN_TICKS);
			player.sendMessage(Text.literal("DASH!"), true);
		}

		// The player moves on their own client, so tell it about the new velocity.
		player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
		world.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.ITEM_WIND_CHARGE_THROW, SoundCategory.PLAYERS, 1.0F, 1.0F);

		return ActionResult.SUCCESS;
	}
}
