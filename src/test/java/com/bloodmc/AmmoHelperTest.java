package com.bloodmc;

import com.bloodmc.weapon.AmmoHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AmmoHelperTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static ItemStack stackOf(Item item, int count) {
		Holder.Reference<Item> holder = item.builtInRegistryHolder();
		if (!holder.areComponentsBound()) {
			holder.bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build());
		}
		return new ItemStack(item, count);
	}

	@Test
	void countAmmoReturnsNegativeOneForInfiniteMelee() {
		SimpleContainer inv = new SimpleContainer(9);
		assertEquals(-1, AmmoHelper.countAmmo(inv, null));
	}

	@Test
	void countAmmoSumsAcrossMultipleStacksAndIgnoresOtherItems() {
		SimpleContainer inv = new SimpleContainer(9);
		inv.setItem(0, stackOf(Items.ARROW, 5));
		inv.setItem(2, stackOf(Items.COAL, 12));
		inv.setItem(5, stackOf(Items.ARROW, 9));
		assertEquals(14, AmmoHelper.countAmmo(inv, Items.ARROW));
		assertEquals(0, AmmoHelper.countAmmo(inv, Items.IRON_INGOT));
	}

	@Test
	void consumeFromContainerRemovesAcrossSplitStacks() {
		SimpleContainer inv = new SimpleContainer(9);
		inv.setItem(0, stackOf(Items.ARROW, 3));
		inv.setItem(3, stackOf(Items.ARROW, 7));

		assertTrue(AmmoHelper.consumeFromContainer(inv, Items.ARROW, 8));
		assertTrue(inv.getItem(0).isEmpty());
		assertEquals(2, inv.getItem(3).getCount());
		assertEquals(2, AmmoHelper.countAmmo(inv, Items.ARROW));
	}

	@Test
	void consumeFromContainerIsAtomicWhenInsufficientAmmo() {
		SimpleContainer inv = new SimpleContainer(9);
		inv.setItem(0, stackOf(Items.ARROW, 4));
		inv.setItem(1, stackOf(Items.ARROW, 3));

		// Requires 8 (e.g. Flare Starburst), only 7 exist -> must fail and leave all 7 intact!
		assertFalse(AmmoHelper.consumeFromContainer(inv, Items.ARROW, 8));
		assertEquals(4, inv.getItem(0).getCount());
		assertEquals(3, inv.getItem(1).getCount());
		assertEquals(7, AmmoHelper.countAmmo(inv, Items.ARROW));
	}

	@Test
	void consumeZeroAlwaysSucceeds() {
		SimpleContainer inv = new SimpleContainer(1);
		assertTrue(AmmoHelper.consumeFromContainer(inv, Items.ARROW, 0));
	}
}
