package com.vabank;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class Casino {
    private Casino() {}

    private static final int MAX_STACKS = 300; // защита от лагов при x1000

    public static void bet(ServerPlayerEntity p) {
        if (!(p.currentScreenHandler instanceof GenericContainerScreenHandler handler)) return;
        Inventory inv = handler.getInventory();

        List<ItemStack> stake = new ArrayList<>();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty()) stake.add(s.copy());
        }
        if (stake.isEmpty()) {
            p.sendMessage(Text.literal("§cСундук пуст, нечего ставить"), true);
            return;
        }
        inv.clear();

        int m = OddsManager.roll(p);
        String name = p.getGameProfile().getName();
        p.getServer().getPlayerManager().broadcast(
                Text.literal("§6[Казино] §f" + name + " §7поставил сундук и выбил §e§lx" + m), false);

        List<ItemStack> out = new ArrayList<>();
        outer:
        for (ItemStack s : stake) {
            long total = (long) s.getCount() * m;
            int max = s.getMaxCount();
            while (total > 0) {
                if (out.size() >= MAX_STACKS) break outer;
                int n = (int) Math.min(total, max);
                out.add(s.copyWithCount(n));
                total -= n;
            }
        }
        out.addAll(bonus(m));

        for (ItemStack s : out) {
            boolean placed = false;
            for (int i = 0; i < inv.size(); i++) {
                if (inv.getStack(i).isEmpty()) {
                    inv.setStack(i, s);
                    placed = true;
                    break;
                }
            }
            if (!placed) p.dropItem(s, false); // лишнее фонтаном
        }
        inv.markDirty();
        handler.sendContentUpdates();

        var world = p.getServerWorld();
        if (m == 0) {
            world.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.PLAYERS, 1f, 0.8f);
            if (ThreadLocalRandom.current().nextInt(10) == 0) { // 10%: сундук обиделся
                ZombieEntity z = EntityType.ZOMBIE.create(world);
                if (z != null) {
                    z.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), 0f, 0f);
                    z.setCustomName(Text.literal("Мимик"));
                    z.setCustomNameVisible(true);
                    world.spawnEntity(z);
                    p.sendMessage(Text.literal("§4Сундук обиделся и ожил!"), true);
                }
            }
        } else if (m >= 25) {
            world.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1f, 1f);
        } else {
            world.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1f, 1f);
        }
    }

    private static List<ItemStack> bonus(int m) {
        List<ItemStack> l = new ArrayList<>();
        if (m >= 1000) {
            l.add(new ItemStack(Items.NETHERITE_HELMET));
            l.add(new ItemStack(Items.NETHERITE_CHESTPLATE));
            l.add(new ItemStack(Items.NETHERITE_LEGGINGS));
            l.add(new ItemStack(Items.NETHERITE_BOOTS));
            l.add(new ItemStack(Items.NETHERITE_SWORD));
            l.add(new ItemStack(Items.ELYTRA));
            l.add(new ItemStack(Items.TOTEM_OF_UNDYING, 3));
            l.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 4));
        } else if (m >= 100) {
            l.add(new ItemStack(Items.NETHERITE_INGOT, 4));
            l.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
            l.add(new ItemStack(Items.DIAMOND, 16));
        } else if (m >= 25) {
            l.add(new ItemStack(Items.DIAMOND, 8));
            l.add(new ItemStack(Items.GOLDEN_APPLE, 4));
            l.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 16));
        }
        return l;
    }
}
