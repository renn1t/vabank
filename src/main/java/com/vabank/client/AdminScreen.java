package com.vabank.client;

import com.vabank.OddsManager;
import com.vabank.Packets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminScreen extends Screen {
    private final List<String> keys = new ArrayList<>();
    private final Map<String, int[]> data = new LinkedHashMap<>();
    private final List<WeightSlider> sliders = new ArrayList<>();
    private int sel = 0;

    public AdminScreen(String snapshot) {
        super(Text.literal("Пульт"));
        for (String part : snapshot.split(";")) {
            if (part.isEmpty()) continue;
            String[] kv = part.split("=", 2);
            if (kv.length < 2) continue;
            String[] nums = kv[1].split(",");
            int[] w = new int[nums.length];
            for (int i = 0; i < nums.length; i++) w[i] = Integer.parseInt(nums[i]);
            data.put(kv[0], w);
            keys.add(kv[0]);
        }
    }

    private String label(String key) {
        return "ALL".equals(key) ? "ВСЕ" : key;
    }

    @Override
    protected void init() {
        sliders.clear();
        if (keys.isEmpty()) return;
        String key = keys.get(sel);
        int[] w = data.get(key);
        int cx = width / 2;
        int top = height / 2 - 70;

        addDrawableChild(ButtonWidget.builder(Text.literal("Цель: " + label(key) + "  (нажми — сменить)"),
                b -> { sel = (sel + 1) % keys.size(); clearAndInit(); })
                .dimensions(cx - 155, top - 30, 310, 20).build());

        for (int i = 0; i < OddsManager.MULTS.length; i++) {
            int col = i / 5, row = i % 5;
            WeightSlider s = new WeightSlider(cx - 155 + col * 160, top + row * 24, 150, 20, i, w, this::refreshLabels);
            sliders.add(s);
            addDrawableChild(s);
        }

        int by = top + 5 * 24 + 6;
        addDrawableChild(ButtonWidget.builder(Text.literal("Применить"),
                b -> ClientPlayNetworking.send(new Packets.SetOdds(key + "|" + OddsManager.csv(w))))
                .dimensions(cx - 155, by, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сброс игрока"),
                b -> ClientPlayNetworking.send(new Packets.SetOdds(key + "|reset")))
                .dimensions(cx - 50, by, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
                .dimensions(cx + 55, by, 100, 20).build());
    }

    private void refreshLabels() {
        for (WeightSlider s : sliders) s.refresh();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }

    private static class WeightSlider extends SliderWidget {
        private final int idx;
        private final int[] w;
        private final Runnable onChange;

        WeightSlider(int x, int y, int width, int height, int idx, int[] w, Runnable onChange) {
            super(x, y, width, height, Text.empty(), Math.min(1.0, w[idx] / 1000.0));
            this.idx = idx;
            this.w = w;
            this.onChange = onChange;
            updateMessage();
        }

        void refresh() { updateMessage(); }

        @Override
        protected void updateMessage() {
            long sum = 0;
            for (int x : w) sum += x;
            double pct = sum > 0 ? 100.0 * w[idx] / sum : 0;
            setMessage(Text.literal("x" + OddsManager.MULTS[idx] + ": " + String.format(Locale.ROOT, "%.1f%%", pct)));
        }

        @Override
        protected void applyValue() {
            w[idx] = (int) Math.round(value * 1000);
            onChange.run();
        }
    }
}
