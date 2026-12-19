package com.example.spearmace;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpearMaceMod implements ModInitializer {
	public static final String MOD_ID = "spearmace";

	/** Re-entrancy guard: the bonus damage below triggers the same damage event again. */
	private static boolean smashing = false;

	/** Highest point each player has reached during their current fall. */
	private static final Map<UUID, Double> PEAK_Y = new HashMap<>();

	public static Item SPEAR_MACE;

	@Override
	public void onInitialize() {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "spear_mace"));

		SPEAR_MACE = Registry.register(Registries.ITEM, key, new Item(
				new Item.Settings()
						.registryKey(key)
						.rarity(Rarity.EPIC)
						.sword(ToolMaterial.DIAMOND, 2.0F, -3.4F)
		));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(SPEAR_MACE));

		// Track fall height ourselves (works in creative, where the built-in counter is unreliable).
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				double y = p.getY();
				if (p.isOnGround() || p.getAbilities().flying || p.isTouchingWater() || p.hasVehicle()) {
					PEAK_Y.put(p.getUuid(), y);
				} else {
					PEAK_Y.merge(p.getUuid(), y, Math::max);
				}
			}
		});

		// Mace behaviour: any hit with the Spear Mace after falling >1.5 blocks smashes.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, baseDamage, damageTaken, blocked) -> {
			if (smashing || blocked || damageTaken <= 0) return;
			if (!(source.getAttacker() instanceof LivingEntity attacker)) return;
			if (!attacker.getMainHandStack().isOf(SPEAR_MACE)) return;
			if (!(target.getEntityWorld() instanceof ServerWorld world)) return;

			double fall = attacker.fallDistance;
			if (attacker instanceof ServerPlayerEntity sp) {
				Double peak = PEAK_Y.get(sp.getUuid());
				if (peak != null && !sp.isOnGround() && !sp.getAbilities().flying) {
					fall = Math.max(fall, peak - sp.getY());
				}
			}
			if (fall <= 1.5) return;

			// Vanilla mace curve: 4/block for the first 3, 2/block up to 8, then 1/block.
			double bonus = Math.min(fall, 3.0) * 4.0
					+ Math.max(0.0, Math.min(fall, 8.0) - 3.0) * 2.0
					+ Math.max(0.0, fall - 8.0);

			smashing = true;
			try {
				target.damage(world, source, (float) bonus);

				// Shockwave: knock back other nearby living things.
				Box area = target.getBoundingBox().expand(3.5);
				for (LivingEntity other : world.getEntitiesByClass(LivingEntity.class, area,
						e -> e != attacker && e != target && e.isAlive())) {
					other.takeKnockback(0.6, target.getX() - other.getX(), target.getZ() - other.getZ());
				}
			} finally {
				smashing = false;
			}

			attacker.fallDistance = 0;
			if (attacker instanceof ServerPlayerEntity sp2) {
				PEAK_Y.put(sp2.getUuid(), sp2.getY());
				sp2.sendMessage(Text.literal("SMASH! +" + (int) bonus), true);
			}
			world.playSound(null, target.getBlockPos(), SoundEvents.ITEM_MACE_SMASH_GROUND,
					SoundCategory.PLAYERS, 1.0F, 1.0F);
		});
	}
}

