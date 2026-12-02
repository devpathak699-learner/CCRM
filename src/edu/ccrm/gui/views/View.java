package edu.ccrm.gui.views;

import edu.ccrm.gui.AppContext;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;

/** One screen of the app. The main frame shows its title/subtitle in the top bar and calls {@link #refresh()}. */
public abstract class View extends JPanel {

    protected final AppContext ctx;
    protected final Navigator nav;

    protected View(AppContext ctx, Navigator nav) {
        super(new BorderLayout(0, 16));
        this.ctx = ctx;
        this.nav = nav;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 28, 24, 28));
    }

    public abstract String id();

    public abstract String title();

    public abstract String subtitle();

    public abstract Icon icon(int size, Color color);

    /** Re-reads data from the services. Called when the view is shown and whenever data changes. */
    public abstract void refresh();
}
