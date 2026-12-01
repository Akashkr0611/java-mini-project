package ui;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Custom {@link JButton} with anti-aliased rounded corners and hover/press states.
 */
public class RoundedButton extends JButton {

    private final Color normalColor;
    private final Color hoverColor;
    private final Color pressColor;
    private final Color borderColor;
    private final int cornerRadius;

    private boolean hovered;
    private boolean pressed;

    public RoundedButton(
            String text,
            Color normalColor,
            Color hoverColor,
            Color pressColor,
            Color foregroundColor,
            Color borderColor,
            int cornerRadius
    ) {
        super(text);
        this.normalColor = normalColor;
        this.hoverColor = hoverColor;
        this.pressColor = pressColor;
        this.borderColor = borderColor;
        this.cornerRadius = cornerRadius;

        setForeground(foregroundColor);
        setFont(new Font("Segoe UI", Font.BOLD, 14));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(120, 40));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    pressed = true;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill = normalColor;
        if (!isEnabled()) {
            fill = UITheme.BORDER_SUBTLE;
        } else if (pressed) {
            fill = pressColor;
        } else if (hovered) {
            fill = hoverColor;
        }

        int width = getWidth();
        int height = getHeight();

        g2.setColor(fill);
        g2.fillRoundRect(0, 0, width - 1, height - 1, cornerRadius, cornerRadius);

        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, width - 1, height - 1, cornerRadius, cornerRadius);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
