package com.you.visuals.module;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;

/** Считает клики мышью за последнюю секунду (CPS). Обновляется каждый тик. */
public final class ClickTracker {

    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown;
    private static boolean rightDown;

    private ClickTracker() { }

    public static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.keyAttack.isDown();
        boolean r = mc.options.keyUse.isDown();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        purge(LEFT, now);
        purge(RIGHT, now);
    }

    private static void purge(ArrayDeque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
    }

    public static int leftCps() { return LEFT.size(); }
    public static int rightCps() { return RIGHT.size(); }
}
