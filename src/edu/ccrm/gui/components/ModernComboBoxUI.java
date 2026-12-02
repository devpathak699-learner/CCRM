package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Rounded combo box with a chevron arrow. Installed globally via {@code UIManager}. */
public class ModernComboBoxUI extends BasicComboBoxUI {

    public static ComponentUI createUI(JComponent c) {
        return new ModernComboBoxUI();
    }

    /** Padded list renderer used for combo popups and lists. */
    public static class PaddedRenderer extends DefaultListCellRenderer implements UIResource {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
            setForeground(Theme.INK);
            setBackground(isSelected ? Theme.PEACH_LIGHT : Theme.SURFACE);
            return this;
        }
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        comboBox.setOpaque(false);
        comboBox.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        comboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        comboBox.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                comboBox.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                comboBox.repaint();
            }
        });
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    protected ListCellRenderer createRenderer() {
        return new PaddedRenderer();
    }

    @Override
    protected JButton createArrowButton() {
        JButton b = new JButton(Icons.chevronDown(16, Theme.INK_MUTED));
        b.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 10));
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        return b;
    }

    @Override
    protected javax.swing.ComboBoxEditor createEditor() {
        javax.swing.plaf.basic.BasicComboBoxEditor.UIResource editor = new javax.swing.plaf.basic.BasicComboBoxEditor.UIResource();
        JComponent field = (JComponent) editor.getEditorComponent();
        field.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        field.setOpaque(false);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                comboBox.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                comboBox.repaint();
            }
        });
        return editor;
    }

    @Override
    protected ComboPopup createPopup() {
        BasicComboPopup popup = new BasicComboPopup(comboBox);
        popup.setBorder(BorderFactory.createLineBorder(Theme.LAVENDER));
        return popup;
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = c.getWidth();
        int h = c.getHeight();
        int arc = Theme.RADIUS_SMALL + 2;
        g2.setColor(c.isEnabled() ? Theme.SURFACE : Theme.LAVENDER_WHITE);
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        boolean editorFocused = comboBox.isEditable() && comboBox.getEditor().getEditorComponent().hasFocus();
        if (comboBox.hasFocus() || editorFocused || comboBox.isPopupVisible()) {
            g2.setColor(Theme.PEACH);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
        } else {
            g2.setColor(Theme.LAVENDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
        }
        g2.dispose();
        super.paint(g, c);
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        // Background is painted (rounded) in paint(); nothing to do here.
    }

    @Override
    public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
        // Render the value as "unselected" so focus doesn't flood it with the selection colour.
        ListCellRenderer<Object> renderer = comboBox.getRenderer();
        Component comp = renderer.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
        comp.setFont(comboBox.getFont());
        if (comp instanceof JComponent) {
            ((JComponent) comp).setOpaque(false);
        }
        currentValuePane.paintComponent(g, comp, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
        if (comp instanceof JComponent) {
            ((JComponent) comp).setOpaque(true);
        }
    }
}
