package com.worldsbeyond.client.anim;

import static com.worldsbeyond.client.anim.Timeline.Ease.*;

/** Shared timing curves for the Explorer Atlas opening and page presentation. */
public final class AtlasTracks {
    private AtlasTracks() {}

    // All values are sampled against elapsed milliseconds from the opening transition.
    public static final Timeline BOOK_SCALE = new Timeline()
        .add(0, 0.55F).add(500, 1.0F, OUT_CUBIC).add(1100, 1.05F, OUT_BACK)
        .add(1400, 1.0F, IN_OUT_SINE);
    public static final Timeline BOOK_TILT = new Timeline()
        .add(0, 0.35F).add(500, 0.12F).add(1100, 0.0F, OUT_CUBIC);
    public static final Timeline COVER_OPEN = new Timeline()
        .add(500, 0.0F).add(1100, 1.0F, OUT_BACK);
    public static final Timeline HAND_SPREAD = new Timeline()
        .add(500, 0.0F).add(1100, 70.0F, OUT_CUBIC);
    public static final Timeline GLOW = new Timeline()
        .add(500, 0.0F).add(800, 1.0F).add(1400, 0.0F, IN_OUT_SINE);
    public static final Timeline MAP_ALPHA = new Timeline()
        .add(1100, 0.0F).add(1500, 1.0F, OUT_CUBIC);
    public static final Timeline UI_ALPHA = new Timeline()
        .add(1500, 0.0F).add(2000, 1.0F, OUT_CUBIC);
    public static final Timeline PAGE_FLUTTER = new Timeline()
        .add(500, 0.0F).add(900, 1.0F).add(1300, 0.0F, IN_OUT_SINE);

    public static long total() { return 2000L; }
}
