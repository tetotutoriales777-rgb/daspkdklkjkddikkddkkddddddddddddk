package com.cynthistuff.mission;

import org.bukkit.inventory.ItemStack;

import java.util.List;

public record Reward(int experience, List<ItemStack> items) {
}
