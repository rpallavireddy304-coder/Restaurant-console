import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** Restaurant Order Routing Console, desktop (Swing) version. */
public class RestaurantApp extends JFrame {

    static class MenuItem {
        final String name, category;
        double price;
        MenuItem(String name, double price, String category) {
            this.name = name; this.price = price; this.category = category;
        }
    }

    static class Order {
        final HashMap<String, Integer> items = new HashMap<>();   // code -> qty
        double subtotal(Map<String, MenuItem> menu) {
            double total = 0;
            for (Map.Entry<String, Integer> e : items.entrySet())
                total += menu.get(e.getKey()).price * e.getValue();
            return total;
        }
    }

    private static final double GST_RATE = 0.05, MAX_PRICE = 10000;
    private static final int MAX_TABLES = 10, MAX_QTY = 20;
    private static final String[] CATEGORIES = {"Starters", "Mains", "Drinks", "Desserts"};
    private static final Color BUSY = new Color(255, 196, 120), FREE = new Color(198, 232, 200);

    private final HashMap<String, MenuItem> menu = new HashMap<>();
    private final HashMap<Integer, Order> activeOrders = new HashMap<>();
    private final HashMap<Integer, Double> salesLog = new HashMap<>();
    private final HashMap<String, Integer> itemsSold = new HashMap<>();
    private int billCounter = 1000, table = 1;
    private boolean partyConfirmed = true;

    // one colour per category, same order as CATEGORIES
    private static final Color[] ACCENT = {new Color(230, 81, 0), new Color(173, 20, 87),
            new Color(0, 121, 107), new Color(94, 53, 177)};
    private static final Color NIGHT = new Color(49, 27, 92);
    private final JPanel menuCard = new JPanel(new GridLayout(2, 2, 16, 16));

    private final JButton[] tableButtons = new JButton[MAX_TABLES];
    private final DefaultTableModel menuModel = model("Code", "Item", "Category", "Price (Rs)");
    private final DefaultTableModel billModel = model("Code", "Item", "Qty", "Amount");
    private final JTable menuTable = table(menuModel), billTable = table(billModel);
    private final JTextField search = new JTextField(16);
    private final JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, MAX_QTY, 1));
    private final JLabel tableTitle = new JLabel(), totals = new JLabel();
    private final JTextArea report = new JTextArea();

    public RestaurantApp() {
        super("Restaurant Order Console");
        add("BRG01", "Veg Burger", 120, "Mains");
        add("PZA02", "Margherita Pizza", 250, "Mains");
        add("PST03", "Penne Pasta", 180, "Mains");
        add("SPR04", "Spring Rolls", 110, "Starters");
        add("SUP05", "Tomato Soup", 90, "Starters");
        add("CLD06", "Cold Coffee", 100, "Drinks");
        add("LMN07", "Fresh Lime Soda", 60, "Drinks");
        add("ICE08", "Ice Cream Sundae", 95, "Desserts");

        JPanel floor = new JPanel(new GridLayout(2, 5, 8, 8));
        for (int i = 0; i < MAX_TABLES; i++) {
            final int t = i + 1;
            JButton b = new JButton();
            b.setOpaque(true);
            b.setContentAreaFilled(false);
            b.setPreferredSize(new Dimension(120, 52));
            b.addActionListener(e -> {
                table = t;
                partyConfirmed = !activeOrders.containsKey(t);
                refresh();
            });
            tableButtons[i] = b;
            floor.add(b);
        }

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(row(new JLabel("Search code or name"), search), BorderLayout.NORTH);
        left.add(new JScrollPane(menuTable));
        left.add(row(new JLabel("Quantity"), qty, button("Add to order", "ADD"),
                button("New item", "NEW"), button("Change price", "PRICE"),
                button("Remove item", "DELETE")), BorderLayout.SOUTH);

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(tableTitle, BorderLayout.NORTH);
        right.add(new JScrollPane(billTable));
        JPanel foot = new JPanel(new BorderLayout());
        foot.add(totals);
        foot.add(row(button("Change quantity", "QTY"), button("Cancel item", "CANCEL"),
                button("Close table and bill", "CLOSE")), BorderLayout.SOUTH);
        right.add(foot, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.55);
        JPanel orders = new JPanel(new BorderLayout(0, 10));
        orders.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        orders.add(floor, BorderLayout.NORTH);
        orders.add(split);

        report.setEditable(false);
        report.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        JTabbedPane tabs = new JTabbedPane();
        menuCard.setBackground(new Color(255, 236, 209));
        menuCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JButton start = new JButton("Start taking orders");
        paint(start, new Color(194, 24, 91));
        start.setFont(start.getFont().deriveFont(18f));
        start.addActionListener(e -> tabs.setSelectedIndex(1));
        JPanel welcome = new JPanel(new BorderLayout());
        welcome.add(new JScrollPane(menuCard));
        JPanel options = new JPanel(new GridLayout(1, 0, 8, 8));
        String[] labels = {"1. Take order / bill", "2. Add menu item", "3. Change price / remove", "4. Daily sales"};
        for (int i = 0; i < labels.length; i++) {
            final int choice = i + 1;
            JButton option = new JButton(labels[i]);
            paint(option, ACCENT[i]);
            option.addActionListener(e -> {
                switch (choice) {
                    case 2:  handle("NEW"); break;
                    case 4:  tabs.setSelectedIndex(2); break;
                    default: tabs.setSelectedIndex(1);
                }
            });
            options.add(option);
        }
        welcome.add(options, BorderLayout.NORTH);
        welcome.add(start, BorderLayout.SOUTH);
        tabs.addTab("Our menu", welcome);
        tabs.addTab("Orders", orders);
        tabs.addTab("Daily sales", new JScrollPane(report));
        tabs.setFont(tabs.getFont().deriveFont(Font.BOLD, 15f));
        add(banner(), BorderLayout.NORTH);
        add(tabs);
        orders.setBackground(new Color(237, 231, 246));
        floor.setOpaque(false);
        tableTitle.setFont(tableTitle.getFont().deriveFont(Font.BOLD, 20f));
        tableTitle.setForeground(NIGHT);
        totals.setFont(totals.getFont().deriveFont(Font.BOLD, 16f));
        totals.setForeground(new Color(173, 20, 87));
        report.setBackground(new Color(255, 248, 225));
        report.setForeground(NIGHT);
        menuTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                           boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, focus, r, c);
                Color accent = color(menu.get((String) t.getValueAt(r, 0)).category);
                setBackground(sel ? accent : tint(accent));
                setForeground(sel ? Color.WHITE : Color.BLACK);
                return this;
            }
        });

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 680);
        setLocationRelativeTo(null);
        refresh();
    }

    // ---------------- switch-case action routing ----------------
    private void handle(String action) {
        switch (action) {
            case "ADD":    addToOrder();   break;
            case "NEW":    newMenuItem();  break;
            case "PRICE":  changePrice();  break;
            case "DELETE": removeItem();   break;
            case "QTY":    changeQty();    break;
            case "CANCEL": cancelItem();   break;
            case "CLOSE":  closeTable();   break;
            default:       say("Unknown action.");
        }
        refresh();
    }

    private void addToOrder() {
        String code = selected(menuTable, "Select a menu item first.");
        if (code == null) return;
        if (!partyConfirmed) {
            if (!confirm("Table " + table + " is occupied. Is this the same party?")) return;
            partyConfirmed = true;
        }
        int n = (Integer) qty.getValue();
        Order order = activeOrders.getOrDefault(table, new Order());
        if (order.items.getOrDefault(code, 0) + n > MAX_QTY) {
            say("Maximum " + MAX_QTY + " per item.");
            return;
        }
        order.items.merge(code, n, Integer::sum);
        activeOrders.put(table, order);
        qty.setValue(1);
    }

    private void changeQty() {
        String code = selected(billTable, "Select an item on the bill first.");
        if (code == null) return;
        String s = ask("New quantity (1-" + MAX_QTY + ")");
        if (s == null) return;
        if (s.matches("[0-9]{1,2}") && Integer.parseInt(s) >= 1 && Integer.parseInt(s) <= MAX_QTY)
            activeOrders.get(table).items.put(code, Integer.parseInt(s));
        else say("Enter a whole number from 1 to " + MAX_QTY + ".");
    }

    private void cancelItem() {
        String code = selected(billTable, "Select an item on the bill first.");
        if (code == null || !confirm("Cancel " + menu.get(code).name + "?")) return;
        Order order = activeOrders.get(table);
        order.items.remove(code);
        if (order.items.isEmpty()) activeOrders.remove(table);
    }

    private void closeTable() {
        Order order = activeOrders.get(table);
        if (order == null) { say("Table " + table + " is free."); return; }
        double sub = order.subtotal(menu), total = sub * (1 + GST_RATE);
        StringBuilder bill = new StringBuilder(String.format(
                "FINAL BILL #%d - Table %d%n%n", billCounter + 1, table));
        order.items.forEach((code, n) -> bill.append(String.format("%s x%d  Rs %.2f%n",
                menu.get(code).name, n, menu.get(code).price * n)));
        bill.append(String.format("%nSubtotal  Rs %.2f%nGST (5%%)  Rs %.2f%nGrand total  Rs %.2f",
                sub, total - sub, total));
        if (!confirm(bill + "\n\nClose this table?")) return;
        salesLog.put(++billCounter, total);
        order.items.forEach((code, n) -> itemsSold.merge(code, n, Integer::sum));
        activeOrders.remove(table);
        partyConfirmed = true;
    }

    // ---------------- menu management ----------------
    private void newMenuItem() {
        JTextField code = new JTextField(), name = new JTextField(), price = new JTextField();
        JComboBox<String> category = new JComboBox<>(CATEGORIES);
        Object[] form = {"Code (e.g. BRG09)", code, "Name", name, "Price (Rs)", price,
                "Category", category};
        if (JOptionPane.showConfirmDialog(this, form, "New item",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        String c = code.getText().trim().toUpperCase(), n = name.getText().trim();
        Double p = parsePrice(price.getText());
        if (!c.matches("[A-Z]{3}[0-9]{2}")) say("Code must be 3 letters and 2 digits.");
        else if (menu.containsKey(c)) say("That code already exists.");
        else if (!n.matches("[A-Za-z][A-Za-z \\-]{0,19}")) say("Name: letters, spaces, hyphens; max 20.");
        else if (menu.values().stream().anyMatch(m -> m.name.equalsIgnoreCase(n)))
            say("That name already exists.");
        else if (p != null) add(c, n, p, (String) category.getSelectedItem());
    }

    private void changePrice() {
        String code = selected(menuTable, "Select a menu item first.");
        if (code == null) return;
        String s = ask("New price for " + menu.get(code).name);
        if (s == null) return;
        Double p = parsePrice(s);
        if (p != null) menu.get(code).price = p;
    }

    private void removeItem() {
        String code = selected(menuTable, "Select a menu item first.");
        if (code == null) return;
        if (activeOrders.values().stream().anyMatch(o -> o.items.containsKey(code)))
            say("Cannot remove: this item is on an open order.");
        else if (confirm("Remove " + menu.get(code).name + "?")) menu.remove(code);
    }

    private Double parsePrice(String s) {
        try {
            double v = Double.parseDouble(s.trim());
            if (v >= 1 && v <= MAX_PRICE) return v;
        } catch (NumberFormatException e) {
            // message below
        }
        say("Price must be a number from 1 to 10000.");
        return null;
    }

    // ---------------- screen updates ----------------
    private void refresh() {
        String q = search.getText().trim().toLowerCase();
        String keep = menuTable.getSelectedRow() < 0 ? null
                : (String) menuTable.getValueAt(menuTable.getSelectedRow(), 0);
        menuModel.setRowCount(0);
        new TreeMap<>(menu).forEach((code, m) -> {
            if ((code + " " + m.name).toLowerCase().contains(q))
                menuModel.addRow(new Object[]{code, m.name, m.category, String.format("%.2f", m.price)});
        });
        for (int r = 0; r < menuModel.getRowCount(); r++)
            if (menuModel.getValueAt(r, 0).equals(keep)) menuTable.setRowSelectionInterval(r, r);

        billModel.setRowCount(0);
        Order order = activeOrders.get(table);
        double sub = 0;
        if (order != null) {
            order.items.forEach((code, n) -> billModel.addRow(new Object[]{
                    code, menu.get(code).name, n, String.format("%.2f", menu.get(code).price * n)}));
            sub = order.subtotal(menu);
        }
        tableTitle.setText("Table " + table + (order == null ? " (free)" : " (occupied)"));
        totals.setText(String.format("Subtotal Rs %.2f   GST Rs %.2f   Total Rs %.2f",
                sub, sub * GST_RATE, sub * (1 + GST_RATE)));

        for (int i = 0; i < MAX_TABLES; i++) {
            Order o = activeOrders.get(i + 1);
            JButton b = tableButtons[i];
            b.setText("Table " + (i + 1) + (o == null ? ": free"
                    : String.format(": Rs %.0f", o.subtotal(menu))));
            b.setBackground(o == null ? FREE : BUSY);
            b.setForeground(Color.BLACK);
            b.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, i + 1 == table ? 3 : 1));
        }

        StringBuilder s = new StringBuilder("Bills\n");
        new TreeMap<>(salesLog).forEach((no, amt) -> s.append(String.format("  #%d  Rs %.2f%n", no, amt)));
        s.append("\nItems sold\n");
        new TreeMap<>(itemsSold).forEach((code, n) -> s.append(String.format("  %s  %-20s %d%n",
                code, menu.containsKey(code) ? menu.get(code).name : "(removed item)", n)));
        double grand = salesLog.values().stream().mapToDouble(Double::doubleValue).sum();
        s.append(String.format("%nTotal bills: %d%nTotal sales: Rs %.2f%nAverage bill: Rs %.2f%n",
                salesLog.size(), grand, salesLog.isEmpty() ? 0 : grand / salesLog.size()));
        s.append("Tables still open: ").append(activeOrders.size());
        report.setText(s.toString());
        drawMenuCard();
    }

    // ---------------- colourful extras ----------------
    private void drawMenuCard() {
        menuCard.removeAll();
        for (String category : CATEGORIES) {
            Color accent = color(category);
            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.setBackground(tint(accent));
            box.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(8, 0, 0, 0, accent),
                    BorderFactory.createEmptyBorder(10, 16, 10, 16)));
            box.add(text(category, accent, new Font(Font.SERIF, Font.BOLD, 26)));
            new TreeMap<>(menu).forEach((code, m) -> {
                if (!m.category.equals(category)) return;
                box.add(Box.createVerticalStrut(10));
                box.add(text(String.format("%s   Rs %.2f", m.name, m.price), Color.BLACK,
                        new Font(Font.SANS_SERIF, Font.BOLD, 17)));
                box.add(text(code, Color.DARK_GRAY, new Font(Font.SANS_SERIF, Font.PLAIN, 12)));
            });
            menuCard.add(box);
        }
        menuCard.revalidate();
        menuCard.repaint();
    }

    private static JPanel banner() {
        JPanel p = new JPanel() {
            protected void paintComponent(Graphics g) {
                ((Graphics2D) g).setPaint(new GradientPaint(0, 0, NIGHT,
                        getWidth(), 0, new Color(230, 81, 0)));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        p.add(text("Spice Route Kitchen", Color.WHITE, new Font(Font.SERIF, Font.BOLD, 32)));
        return p;
    }

    private static JLabel text(String s, Color c, Font f) {
        JLabel l = new JLabel(s);
        l.setForeground(c);
        l.setFont(f);
        return l;
    }

    private static Color color(String category) {
        return ACCENT[Arrays.asList(CATEGORIES).indexOf(category)];
    }

    private static Color tint(Color c) {
        return new Color((c.getRed() + 1020) / 5, (c.getGreen() + 1020) / 5, (c.getBlue() + 1020) / 5);
    }

    private static void paint(JButton b, Color c) {
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBackground(c);
        b.setForeground(Color.WHITE);
        b.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    // ---------------- helpers ----------------
    private void add(String code, String name, double price, String category) {
        menu.put(code, new MenuItem(name, price, category));
    }

    private JButton button(String label, String action) {
        JButton b = new JButton(label);
        b.addActionListener(e -> handle(action));
        boolean danger = action.equals("DELETE") || action.equals("CANCEL");
        paint(b, danger ? new Color(198, 40, 40)
                : action.equals("ADD") || action.equals("CLOSE") ? new Color(46, 125, 50) : NIGHT);
        return b;
    }

    private static JPanel row(JComponent... parts) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent c : parts) p.add(c);
        return p;
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(26);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return t;
    }

    private String selected(JTable t, String message) {
        if (t.getSelectedRow() < 0) { say(message); return null; }
        return (String) t.getValueAt(t.getSelectedRow(), 0);
    }

    private void say(String message) { JOptionPane.showMessageDialog(this, message); }

    private String ask(String message) {
        String s = JOptionPane.showInputDialog(this, message);
        return s == null ? null : s.trim();
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void printOptionsAndMenu() {
        System.out.println("OPTIONS\n 1. Take order / bill\n 2. Add menu item"
                + "\n 3. Change price / remove\n 4. Daily sales\n\nMENU");
        new TreeMap<>(menu).forEach((code, m) -> System.out.printf("%-7s %-20s %-10s Rs %8.2f%n",
                code, m.name, m.category, m.price));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            RestaurantApp app = new RestaurantApp();
            app.printOptionsAndMenu();
            app.setVisible(true);
        });
    }
}