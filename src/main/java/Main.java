import gui.MainFrame;

import javax.swing.*;
import java.awt.*;

/**
 * Contest Testing System - Main Entry Point
 * IOI/ICPC Testcase Preparation & Validation Tool
 */
public class Main {

    public static void main(String[] args) {
        setupLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }

    private static void setupLookAndFeel() {
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatDarkLaf");
        } catch (Exception e) {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ex) { /* default */ }
        }

        UIManager.put("Button.arc",                     10);
        UIManager.put("Component.arc",                  8);
        UIManager.put("TextComponent.arc",              6);
        UIManager.put("ScrollBar.thumbArc",             6);
        UIManager.put("ScrollBar.width",                10);
        UIManager.put("TabbedPane.showTabSeparators",   true);
        UIManager.put("TabbedPane.tabHeight",           40);
        UIManager.put("TabbedPane.selectedBackground",  new Color(40, 45, 68));
        UIManager.put("TabbedPane.hoverBackground",     new Color(32, 36, 55));
        UIManager.put("Table.rowHeight",                26);
        UIManager.put("Table.showHorizontalLines",      true);
        UIManager.put("Table.showVerticalLines",        false);
        UIManager.put("SplitPane.dividerSize",          6);
        UIManager.put("ProgressBar.arc",                6);
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
    }
}
