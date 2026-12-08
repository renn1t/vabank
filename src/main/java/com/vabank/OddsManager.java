package com.vabank;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class OddsManager {
    private OddsManager() {}

    public static final int[] MULTS   = {0, 1, 2, 5, 10, 15, 25, 50, 100, 1000};
    /** Стандарт: x0+x1 = 10%, остальное 90%. Сумма = 1000. */
    public static final int[] DEFAULT = {40, 60, 300, 220, 150, 100, 60, 40, 25, 5};

    public static volatile int[] global = DEFAULT.clone();
    public static final Map<UUID, int[]> personal = new ConcurrentHashMap<>();

    public static int[] weightsFor(UUID id) {
        int[] w = personal.get(id);
        return w != null ? w : global;
    }

    public static int roll(ServerPlayerEntity p) {
        int[] w = weightsFor(p.getUuid());
        int sum = 0;
        for (int x : w) sum += x;
        if (sum <= 0) return 1;
        int r = ThreadLocalRandom.current().nextInt(sum);
        for (int i = 0; i < w.length; i++) {
            r -= w[i];
            if (r < 0) return MULTS[i];
        }
        return 1;
    }

    /** Возвращает null, если строка плохая. */
    public static int[] parse(String csv) {
        try {
            String[] p = csv.split(",");
            if (p.length != MULTS.length) return null;
            int[] w = new int[p.length];
            int sum = 0;
            for (int i = 0; i < p.length; i++) {
                w[i] = Math.max(0, Math.min(100000, Integer.parseInt(p[i].trim())));
                sum += w[i];
            }
            return sum > 0 ? w : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static String csv(int[] w) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(w[i]);
        }
        return sb.toString();
    }

    public static String snapshot(MinecraftServer server) {
        StringBuilder sb = new StringBuilder("ALL=").append(csv(global));
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            sb.append(';').append(p.getGameProfile().getName()).append('=').append(csv(weightsFor(p.getUuid())));
        }
        return sb.toString();
    }
}
