package com.bloodmc.registry;

import com.bloodmc.BloodMC;
import com.bloodmc.weapon.BloodWeaponItem;
import com.bloodmc.weapon.BloodWeaponType;
import com.bloodmc.weapon.GunsAkimboItem;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Function;

public final class BloodItems {
	// --- 12 Blood Weapons ---
	public static final BloodWeaponItem PITCHFORK = registerWeapon(BloodWeaponType.PITCHFORK, 1);
	public static final BloodWeaponItem FLARE_PISTOL = registerWeapon(BloodWeaponType.FLARE_PISTOL, 1);
	public static final BloodWeaponItem SAWED_OFF = registerWeapon(BloodWeaponType.SAWED_OFF, 1);
	public static final BloodWeaponItem TOMMY_GUN = registerWeapon(BloodWeaponType.TOMMY_GUN, 1);
	public static final BloodWeaponItem NAPALM_LAUNCHER = registerWeapon(BloodWeaponType.NAPALM_LAUNCHER, 1);
	public static final BloodWeaponItem TNT_BUNDLE = registerWeapon(BloodWeaponType.TNT_BUNDLE, 32);
	public static final BloodWeaponItem PROXIMITY_DETONATOR = registerWeapon(BloodWeaponType.PROXIMITY_DETONATOR, 16);
	public static final BloodWeaponItem REMOTE_DETONATOR = registerWeapon(BloodWeaponType.REMOTE_DETONATOR, 1);
	public static final BloodWeaponItem AEROSOL_CAN = registerWeapon(BloodWeaponType.AEROSOL_CAN, 1);
	public static final BloodWeaponItem TESLA_CANNON = registerWeapon(BloodWeaponType.TESLA_CANNON, 1);
	public static final BloodWeaponItem LIFE_LEECH = registerWeapon(BloodWeaponType.LIFE_LEECH, 1);
	public static final BloodWeaponItem VOODOO_DOLL = registerWeapon(BloodWeaponType.VOODOO_DOLL, 1);

	// --- 9 Craftable Ammo Items ---
	public static final Item FLARE = registerItem("flare", props -> new Item(props.stacksTo(64)));
	public static final Item SHOTGUN_SHELL = registerItem("shotgun_shell", props -> new Item(props.stacksTo(64)));
	public static final Item TOMMY_BULLET = registerItem("tommy_bullet", props -> new Item(props.stacksTo(64)));
	public static final Item GASOLINE_CAN = registerItem("gasoline_can", props -> new Item(props.stacksTo(64)));
	public static final Item AEROSOL_CAN_AMMO = registerItem("aerosol_can_ammo", props -> new Item(props.stacksTo(64)));
	public static final Item TESLA_CHARGE = registerItem("tesla_charge", props -> new Item(props.stacksTo(64)));
	public static final Item TRAPPED_SOUL = registerItem("trapped_soul", props -> new Item(props.stacksTo(64)));
	public static final Item VOODOO_ESSENCE = registerItem("voodoo_essence", props -> new Item(props.stacksTo(64)));
	public static final Item REMOTE_TNT = registerItem("remote_tnt", props -> new Item(props.stacksTo(32)));

	// --- Powerups ---
	public static final GunsAkimboItem GUNS_AKIMBO = registerItem("guns_akimbo", props -> new GunsAkimboItem(props.stacksTo(16)));

	// --- 4 Projectile Visual Items (used by ThrownItemRenderer) ---
	public static final Item PROJ_FLARE = registerItem("proj_flare", props -> new Item(props.stacksTo(1)));
	public static final Item PROJ_NAPALM = registerItem("proj_napalm", props -> new Item(props.stacksTo(1)));
	public static final Item PROJ_TESLA = registerItem("proj_tesla", props -> new Item(props.stacksTo(1)));
	public static final Item PROJ_SOUL = registerItem("proj_soul", props -> new Item(props.stacksTo(1)));

	// --- Creative Tab ---
	public static final CreativeModeTab ARSENAL_TAB = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "arsenal"),
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.bloodmc.arsenal"))
					.icon(() -> new ItemStack(PITCHFORK))
					.displayItems((params, output) -> {
						output.accept(PITCHFORK);
						output.accept(FLARE_PISTOL);
						output.accept(SAWED_OFF);
						output.accept(TOMMY_GUN);
						output.accept(NAPALM_LAUNCHER);
						output.accept(TNT_BUNDLE);
						output.accept(PROXIMITY_DETONATOR);
						output.accept(REMOTE_DETONATOR);
						output.accept(AEROSOL_CAN);
						output.accept(TESLA_CANNON);
						output.accept(LIFE_LEECH);
						output.accept(VOODOO_DOLL);

						output.accept(FLARE);
						output.accept(SHOTGUN_SHELL);
						output.accept(TOMMY_BULLET);
						output.accept(GASOLINE_CAN);
						output.accept(AEROSOL_CAN_AMMO);
						output.accept(TESLA_CHARGE);
						output.accept(TRAPPED_SOUL);
						output.accept(VOODOO_ESSENCE);
						output.accept(REMOTE_TNT);

						output.accept(GUNS_AKIMBO);
					})
					.build()
	);

	private BloodItems() {}

	private static BloodWeaponItem registerWeapon(BloodWeaponType type, int maxStack) {
		return registerItem(type.getId(), props -> {
			Item.Properties p = props.stacksTo(maxStack);
			if (maxStack == 1) {
				p = p.enchantable(14);
			}
			return new BloodWeaponItem(type, p);
		});
	}

	private static <T extends Item> T registerItem(String name, Function<Item.Properties, T> factory) {
		Identifier id = Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item.Properties properties = new Item.Properties().setId(key);
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties));
	}

	public static void init() {
		// Triggers static registration
	}
}
