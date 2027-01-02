package com.frostbound;

/** Связь сервера и экрана в одиночной игре. */
public class Shared {
    public static volatile float fog = 0f;   // 0..1
    public static volatile int face = 0;     // 1 мертвец, 2 паук
    public static volatile long faceUntil = 0L;

    public static void showFace(int which, int millis) {
        face = which;
        faceUntil = System.currentTimeMillis() + millis;
    }
}
