package de.unibremen.marsmod.registry;

import net.minecraft.world.level.material.MapColor;

/** The colours of the plastic blocks: white, and one for each pigment. */
public enum PlasticColor {
    WHITE("white", MapColor.SNOW),
    BLACK("black", MapColor.COLOR_BLACK),
    BROWN("brown", MapColor.COLOR_ORANGE),
    CYAN("cyan", MapColor.WARPED_WART_BLOCK),
    GOLD("gold", MapColor.GOLD),
    PURPLE("purple", MapColor.COLOR_PURPLE),
    RED("red", MapColor.FIRE),
    YELLOW("yellow", MapColor.COLOR_YELLOW);

    private final String id;
    private final MapColor mapColor;

    PlasticColor(String id, MapColor mapColor) {
        this.id = id;
        this.mapColor = mapColor;
    }

    public String id() {
        return id;
    }

    public MapColor mapColor() {
        return mapColor;
    }
}
