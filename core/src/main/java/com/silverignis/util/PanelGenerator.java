package com.silverignis.util;

import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Battlefield.PanelType;

import java.util.Arrays;

public class PanelGenerator {

    public static PanelType[][] generatePanels() {
        PanelType[][] panels = new PanelType[Battlefield.COLS][Battlefield.ROWS];
        for (PanelType[] column : panels) Arrays.fill(column, PanelType.NORMAL);
        return panels;
    }

    /** One front column per team, meeting at the center line. */
    public static PanelType[][] generateMixedPanels() {
        PanelType[][] panels = generatePanels();
        int center = Battlefield.COLS / 2;
        Arrays.fill(panels[center - 1], PanelType.NATURE);
        Arrays.fill(panels[center], PanelType.NATURE);
        return panels;
    }
}
