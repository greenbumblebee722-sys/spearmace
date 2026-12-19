package com.example.spearmace;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Box;

public class SpearMaceMod implements ModInitializer {
	public static final String MOD_ID = "spearmace";

	/** Re-entrancy guard: the bonus damage below triggers the same damage event again. */
	private static boolean smashing = false;

	public static Item SPEAR_MACE;

	@Override
	public void onInitialize() {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "spear_mace"));

		// Same spear component set as vanilla (jab, charge/lunge, reach, swing animation, etc.),
		// built on the diamond tier. Arguments follow the vanilla spear tuning:
		// swing time, charge damage multiplier, charge delay,
		// dismount (time, speed), knockback (time, speed), damage (time, speed)
		SPEAR_MACE = Registry.register(Registries.ITEM, key, new Item(
				new Item.Settings()
						.registryKey(key)
						.rarity(Rarity.EPIC)
						.spear(ToolMaterial.DIAMOND, 0.95F, 0.95F, 0.5F, 2.5F, 8.5F, 6.75F, 5.1F, 11.25F, 4.6F)
		));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(SPEAR_MACE));

		// Mace behaviour: any hit with the Spear Mace after falling >1.5 blocks smashes.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, baseDamage, damageTaken, blocked) -> {
			if (smashing || blocked || damageTaken <= 0) return;
			if (!(source.getAttacker() instanceof LivingEntity attacker)) return;
			if (!attacker.getMainHandStack().isOf(SPEAR_MACE)) return;
			if (!(target.getEntityWorld() instanceof ServerWorld world)) return;

			double fall = attacker.fallDistance;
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
					double dx = other.getX() - target.getX();
					double dz = other.getZ() - target.getZ();
					double len = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
					other.addVelocity(dx / len * 0.6, 0.4, dz / len * 0.6);
					other.velocityModified = true;
				}
			} finally {
				smashing = false;
			}

			attacker.fallDistance = 0;
			world.playSound(null, target.getBlockPos(), SoundEvents.ITEM_MACE_SMASH_GROUND,
					SoundCategory.PLAYERS, 1.0F, 1.0F);
		});
	}
}
