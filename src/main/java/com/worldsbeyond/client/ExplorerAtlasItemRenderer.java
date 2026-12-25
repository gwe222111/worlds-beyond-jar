package com.worldsbeyond.client;

import com.worldsbeyond.core.ExplorerAtlasItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** GeckoLib renderer used for the Atlas in hand, inventory and item frames. */
public final class ExplorerAtlasItemRenderer extends GeoItemRenderer<ExplorerAtlasItem> {
    public ExplorerAtlasItemRenderer() {
        super(new ExplorerAtlasItemModel());
    }
}
