package net.necrocraft.util;

import net.minecraft.world.item.ItemStack;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

import java.util.ArrayList;
import java.util.List;

public class DropBonus {
    private DropBonus() {
    }

    public static int multiplier(AbstractMinion minion) {
        if (minion.hasPermission(MinionPermission.DOUBLE_DROPS)) {
            return 2;
        }
        return 1;
    }

    public static List<ItemStack> apply(AbstractMinion minion, List<ItemStack> drops) {
        int factor = multiplier(minion);
        if (factor == 1) {
            return drops;
        }
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            int remaining = drop.getCount() * factor;
            int max = drop.getMaxStackSize();
            while (remaining > 0) {
                int size = Math.min(remaining, max);
                result.add(drop.copyWithCount(size));
                remaining -= size;
            }
        }
        return result;
    }
}
