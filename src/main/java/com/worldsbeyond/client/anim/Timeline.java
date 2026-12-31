package com.worldsbeyond.client.anim;

import java.util.ArrayList;
import java.util.List;

/** Small deterministic millisecond-based animation track with clamped interpolation. */
public final class Timeline {
    public enum Ease {
        LINEAR, OUT_CUBIC, IN_OUT_SINE, OUT_BACK
    }

    private record Key(long timeMs, float value, Ease easeToNext) {}
    private final List<Key> keys = new ArrayList<>();

    public Timeline add(long timeMs, float value) {
        return add(timeMs, value, Ease.LINEAR);
    }

    public Timeline add(long timeMs, float value, Ease easeToNext) {
        if (timeMs < 0L) throw new IllegalArgumentException("Timeline time cannot be negative");
        if (!keys.isEmpty() && timeMs <= keys.get(keys.size() - 1).timeMs()) {
            throw new IllegalArgumentException("Timeline keys must be added in strictly increasing time order");
        }
        keys.add(new Key(timeMs, value, easeToNext == null ? Ease.LINEAR : easeToNext));
        return this;
    }

    /** Returns the interpolated value at elapsed milliseconds, clamped to the track ends. */
    public float sample(long elapsedMs) {
        if (keys.isEmpty()) return 0.0F;
        if (elapsedMs <= keys.get(0).timeMs()) return keys.get(0).value();
        Key last = keys.get(keys.size() - 1);
        if (elapsedMs >= last.timeMs()) return last.value();

        for (int i = 0; i < keys.size() - 1; i++) {
            Key from = keys.get(i);
            Key to = keys.get(i + 1);
            if (elapsedMs <= to.timeMs()) {
                float t = (elapsedMs - from.timeMs()) / (float)(to.timeMs() - from.timeMs());
                t = ease(t, from.easeToNext());
                return from.value() + (to.value() - from.value()) * t;
            }
        }
        return last.value();
    }

    private static float ease(float t, Ease ease) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        return switch (ease) {
            case LINEAR -> t;
            case OUT_CUBIC -> 1.0F - (float)Math.pow(1.0F - t, 3.0);
            case IN_OUT_SINE -> (float)(-(Math.cos(Math.PI * t) - 1.0) * 0.5);
            case OUT_BACK -> {
                float c1 = 1.70158F;
                float c3 = c1 + 1.0F;
                yield 1.0F + c3 * (float)Math.pow(t - 1.0F, 3.0)
                    + c1 * (float)Math.pow(t - 1.0F, 2.0);
            }
        };
    }
}
