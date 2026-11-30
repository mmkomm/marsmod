package de.unibremen.marsmod.world;

/** Added to the vanilla SurfaceSystem by a mixin: tells whether it builds the surface of Mars. */
public interface MarsSurfaceSystem {
    boolean marsmod$isMars();
}
