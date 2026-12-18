package de.unibremen.marsmod.client;

import de.unibremen.marsmod.MarsMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

/** The screen of the box and the large box, from one image: the large box repeats the three rows of slots. */
public class BoxScreen extends AbstractContainerScreen<ChestMenu> {
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(MarsMod.MODID, "textures/gui/box.png");
    private static final int WIDTH = 176;
    private static final int HEADER = 17;
    private static final int ROWS = 54;
    /** Height of the part below the slots of the box, with the inventory of the player. */
    private static final int FOOTER = 166 - HEADER - ROWS;

    public BoxScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEADER + menu.getRowCount() * 18 + 1 + FOOTER);
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int y = part(graphics, topPos, 0, HEADER);
        for (int row = 0; row < menu.getRowCount(); row += 3) {
            y = part(graphics, y, HEADER, ROWS);
        }
        y = part(graphics, y, HEADER + ROWS + 1, 1);    // the slots of the inventory are one pixel lower than in the image
        part(graphics, y, HEADER + ROWS, FOOTER);
    }

    private int part(GuiGraphicsExtractor graphics, int y, int v, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, y, 0.0F, v, WIDTH, height, 256, 256);
        return y + height;
    }
}
