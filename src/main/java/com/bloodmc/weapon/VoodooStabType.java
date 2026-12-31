package com.bloodmc.weapon;

import net.minecraft.util.RandomSource;

/**
 * Authentic Blood 4-point Voodoo Doll primary stab variants.
 * Eye stab (vdfire4) is a critical hit with the highest damage and plays Caleb's maniacal laugh.
 */
public enum VoodooStabType {
	CHEST("vdfire1", 9.0f, false),
	SHOULDER("vdfire2", 7.0f, false),
	GROIN("vdfire3", 12.0f, false),
	EYE("vdfire4", 18.0f, true);

	private final String qavName;
	private final float damage;
	private final boolean critical;

	VoodooStabType(String qavName, float damage, boolean critical) {
		this.qavName = qavName;
		this.damage = damage;
		this.critical = critical;
	}

	public String getQavName() {
		return qavName;
	}

	public float getDamage() {
		return damage;
	}

	public boolean isCritical() {
		return critical;
	}

	public static VoodooStabType selectRandom(RandomSource random) {
		VoodooStabType[] values = values();
		return values[random.nextInt(values.length)];
	}
}
