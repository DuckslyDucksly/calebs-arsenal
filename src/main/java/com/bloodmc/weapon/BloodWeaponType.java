package com.bloodmc.weapon;

import com.bloodmc.registry.BloodItems;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public enum BloodWeaponType {
	PITCHFORK(
			"pitchfork", "Pitchfork",
			8, 14,
			null, 0, 0,
			true, false,
			"forkup", "forkidle", "pfork", "pfork", null,
			null, null, null, null
	),
	FLARE_PISTOL(
			"flare_pistol", "Flare Pistol",
			8, 22,
			() -> BloodItems.FLARE, 1, 8,
			false, false,
			"flarup", "flaridle", "flarfir2", "flarfir2", null,
			"flar2up", "flar2i", "flar2fir", "flar2f"
	),
	SAWED_OFF(
			"sawed_off", "Sawed-Off Shotgun",
			9, 20,
			() -> BloodItems.SHOTGUN_SHELL, 1, 2,
			false, false,
			"shotup", "shoti3", "shotf1", "shotf3", "shotl1",
			"2shotup", "2shoti", "2shotfir", "2shotf2"
	),
	TOMMY_GUN(
			"tommy_gun", "Tommy Gun",
			2, 2,
			() -> BloodItems.TOMMY_BULLET, 1, 1,
			true, true,
			"tomup", "tomidle", "tomfire", "tomspred", null,
			"2tomup", "2tomidle", "2tomfire", "2tomalt"
	),
	NAPALM_LAUNCHER(
			"napalm_launcher", "Napalm Launcher",
			14, 26,
			() -> BloodItems.GASOLINE_CAN, 1, 4,
			false, false,
			"napup", "napidle", "napfire", "napfire", null,
			"2napup", "2napidle", "2napfire", "2napfir2"
	),
	TNT_BUNDLE(
			"tnt_bundle", "TNT Bundle",
			12, 14,
			() -> BloodItems.TNT_BUNDLE, 1, 1,
			false, false,
			"bunup", "bunidle", "bunthro", "bundrop", null,
			null, null, null, null
	),
	PROXIMITY_DETONATOR(
			"proximity_detonator", "Proximity Detonator",
			12, 12,
			() -> BloodItems.PROXIMITY_DETONATOR, 1, 1,
			false, false,
			"proxup", "proxidle", "proxthro", "proxdrop", null,
			null, null, null, null
	),
	REMOTE_DETONATOR(
			"remote_detonator", "Remote Detonator",
			12, 10,
			() -> BloodItems.REMOTE_TNT, 1, 0,
			false, false,
			"remup1", "remidle1", "remthro", "remfire", null,
			null, null, null, null
	),
	AEROSOL_CAN(
			"aerosol_can", "Aerosol Can",
			2, 20,
			() -> BloodItems.AEROSOL_CAN_AMMO, 1, 10,
			true, false,
			"canpref", "canidle", "canfire", "canthro", null,
			null, null, null, null
	),
	TESLA_CANNON(
			"tesla_cannon", "Tesla Cannon",
			3, 30,
			() -> BloodItems.TESLA_CHARGE, 1, 15,
			true, false,
			"sgunup", "sgunidl1", "sgunfir1", "sgunfir4", null,
			"2sgunup", "2sgunidl", "2sgunfir", "2sgunalt"
	),
	LIFE_LEECH(
			"life_leech", "Life Leech",
			4, 24,
			() -> BloodItems.TRAPPED_SOUL, 1, 8,
			true, false,
			"stafup", "stafidl1", "stafire1", "stafire4", null,
			null, null, null, null
	),
	VOODOO_DOLL(
			"voodoo_doll", "Voodoo Doll",
			10, 26,
			() -> BloodItems.VOODOO_ESSENCE, 1, 10,
			false, false,
			"vdup", "vdidle1", "vdfire1", "vdspel1", null,
			null, null, null, null
	);

	private final String id;
	private final String displayName;
	private final int primaryCooldownTicks;
	private final int altCooldownTicks;
	@Nullable
	private final Supplier<Item> ammoSupplier;
	private final int primaryAmmoCost;
	private final int altAmmoCost;
	private final boolean primaryAuto;
	private final boolean altAuto;
	private final String upQav;
	private final String idleQav;
	private final String fireQav;
	private final String altQav;
	@Nullable
	private final String reloadQav;
	@Nullable
	private final String akimboUpQav;
	@Nullable
	private final String akimboIdleQav;
	@Nullable
	private final String akimboFireQav;
	@Nullable
	private final String akimboAltQav;

	BloodWeaponType(
			String id,
			String displayName,
			int primaryCooldownTicks,
			int altCooldownTicks,
			@Nullable Supplier<Item> ammoSupplier,
			int primaryAmmoCost,
			int altAmmoCost,
			boolean primaryAuto,
			boolean altAuto,
			String upQav,
			String idleQav,
			String fireQav,
			String altQav,
			@Nullable String reloadQav,
			@Nullable String akimboUpQav,
			@Nullable String akimboIdleQav,
			@Nullable String akimboFireQav,
			@Nullable String akimboAltQav
	) {
		this.id = id;
		this.displayName = displayName;
		this.primaryCooldownTicks = primaryCooldownTicks;
		this.altCooldownTicks = altCooldownTicks;
		this.ammoSupplier = ammoSupplier;
		this.primaryAmmoCost = primaryAmmoCost;
		this.altAmmoCost = altAmmoCost;
		this.primaryAuto = primaryAuto;
		this.altAuto = altAuto;
		this.upQav = upQav;
		this.idleQav = idleQav;
		this.fireQav = fireQav;
		this.altQav = altQav;
		this.reloadQav = reloadQav;
		this.akimboUpQav = akimboUpQav;
		this.akimboIdleQav = akimboIdleQav;
		this.akimboFireQav = akimboFireQav;
		this.akimboAltQav = akimboAltQav;
	}

	public String getId() { return id; }
	public String getDisplayName() { return displayName; }
	public int getPrimaryCooldownTicks() { return primaryCooldownTicks; }
	public int getAltCooldownTicks() { return altCooldownTicks; }
	@Nullable
	public Item getAmmoItem() { return ammoSupplier != null ? ammoSupplier.get() : null; }
	public int getPrimaryAmmoCost() { return primaryAmmoCost; }
	public int getAltAmmoCost() { return altAmmoCost; }
	public boolean isPrimaryAuto() { return primaryAuto; }
	public boolean isAltAuto() { return altAuto; }
	public String getUpQav() { return upQav; }
	public String getIdleQav() { return idleQav; }
	public String getFireQav() { return fireQav; }
	public String getAltQav() { return altQav; }
	@Nullable
	public String getReloadQav() { return reloadQav; }
	@Nullable
	public String getAkimboUpQav() { return akimboUpQav; }
	@Nullable
	public String getAkimboIdleQav() { return akimboIdleQav; }
	@Nullable
	public String getAkimboFireQav() { return akimboFireQav; }
	@Nullable
	public String getAkimboAltQav() { return akimboAltQav; }

	public boolean supportsAkimbo() {
		return akimboIdleQav != null;
	}

	public String getEffectiveUpQav(boolean akimbo) {
		return (akimbo && akimboUpQav != null) ? akimboUpQav : upQav;
	}

	public String getEffectiveIdleQav(boolean akimbo) {
		return (akimbo && akimboIdleQav != null) ? akimboIdleQav : idleQav;
	}

	public String getEffectiveFireQav(boolean akimbo) {
		return (akimbo && akimboFireQav != null) ? akimboFireQav : fireQav;
	}

	public String getEffectiveAltQav(boolean akimbo) {
		return (akimbo && akimboAltQav != null) ? akimboAltQav : altQav;
	}

	public boolean isSelfConsumingThrowable() {
		return this == TNT_BUNDLE || this == PROXIMITY_DETONATOR;
	}
}
