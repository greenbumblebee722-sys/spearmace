package com.example.spearmace;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class SpearMaceMod implements ModInitializer {
	public static final String MOD_ID = "spearmace";

	public static Item SPEAR_MACE;

	@Override
	public void onInitialize() {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "spear_mace"));

		// A real vanilla MaceItem (same smash, knockback, sounds; Density/Breach/Wind Burst work),
		// plus: disables shields for 5 seconds (like an axe), dash and launch on right-click.
		SPEAR_MACE = Registry.register(Registries.ITEM, key, new SpearMaceItem(
				new Item.Settings()
						.registryKey(key)
						.rarity(Rarity.EPIC)
						.maxDamage(500)
						.repairable(Items.BREEZE_ROD)
						.enchantable(15)
						.attributeModifiers(MaceItem.createAttributeModifiers())
						.component(DataComponentTypes.TOOL, MaceItem.createToolComponent())
						.component(DataComponentTypes.WEAPON, new WeaponComponent(2, 5.0F))
		));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(SPEAR_MACE));
	}
}
