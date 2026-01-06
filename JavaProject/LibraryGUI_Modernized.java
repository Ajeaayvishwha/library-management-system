import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Enumeration;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/**
 * Modernized Library GUI - improved UI, icons, nicer table, toolbar, status bar.
 * Save as LibraryGUI_Modernized.java
 * Compile: javac LibraryGUI_Modernized.java
 * Run: java LibraryGUI_Modernized
 *
 * This file keeps the same Database and Book logic but upgrades the interface:
 * - Nimbus look-and-feel (if available) + larger default font
 * - Top toolbar with icon-buttons (Add/Edit/Delete/Issue/Return/Refresh)
 * - Stylish search panel with placeholder text
 * - Alternating row colors, status badges, larger row height
 * - Disabled action buttons when nothing selected
 * - Bottom status bar showing book counts
 * - Small helper method creates lightweight vector icons
 */
public class LibraryGUI_Modernized extends JFrame {
    private final Database db;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField;
    private final JComboBox<String> searchTypeBox;
    private final JCheckBox availabilityFilter;

    private final JButton addBtn, editBtn, delBtn, issueBtn, retBtn, refreshBtn;
    private final JLabel statusBar;

    public LibraryGUI_Modernized() throws IOException {
        super("Online Library Management - Modern UI");

        // --- Look & Feel and global font tweaks ---
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) { UIManager.setLookAndFeel(info.getClassName()); break; }
            }
        } catch (Exception ignored) {}
        // increase default font for readability
        Font base = new Font("SansSerif", Font.PLAIN, 14);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object k = keys.nextElement();
            Object v = UIManager.get(k);
            if (v instanceof Font) UIManager.put(k, base);
        }

        db = new Database("books.csv");

        // Table setup
        String[] cols = {"ISBN", "Title", "Author", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(8, 4));
        table.setAutoCreateRowSorter(true);
        // nicer selection color
        table.setSelectionBackground(new Color(0xFFCC66));
        table.setSelectionForeground(Color.black);

        // alternating row renderer + status badge renderer
        table.setDefaultRenderer(Object.class, new AlternatingRowRenderer());

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Controls
        addBtn = createToolbarButton("Add", createIcon(new Color(0x2E8B57), '+'));
        editBtn = createToolbarButton("Edit", createIcon(new Color(0x1E90FF), '\u270E'));
        delBtn = createToolbarButton("Delete", createIcon(new Color(0xE05050), 'X'));
        issueBtn = createToolbarButton("Issue", createIcon(new Color(0xFF8C00), '\u2192'));
        retBtn = createToolbarButton("Return", createIcon(new Color(0x9ACD32), '\u2190'));
        refreshBtn = createToolbarButton("Refresh", createIcon(new Color(0x4682B4), '\u21BB'));

        searchField = new JTextField(20);
        setPlaceholder(searchField, "Search books...");
        String[] searchTypes = {"Title", "Author", "ISBN"};
        searchTypeBox = new JComboBox<>(searchTypes);
        JButton searchBtn = new JButton("Search");
        availabilityFilter = new JCheckBox("Only available");

        // Top toolbar
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        toolbar.setBorder(new EmptyBorder(6,6,6,6));
        toolbar.add(addBtn); toolbar.add(editBtn); toolbar.add(delBtn);
        toolbar.addSeparator(new Dimension(12,0));
        toolbar.add(issueBtn); toolbar.add(retBtn);
        toolbar.addSeparator(new Dimension(12,0));
        toolbar.add(refreshBtn);
        toolbar.add(Box.createHorizontalGlue());

        // Search panel on top-right
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        searchPanel.setOpaque(false);
        searchPanel.add(searchField); searchPanel.add(searchTypeBox);
        searchPanel.add(searchBtn); searchPanel.add(availabilityFilter);

        JPanel topCombined = new JPanel(new BorderLayout());
        topCombined.add(toolbar, BorderLayout.WEST);
        topCombined.add(searchPanel, BorderLayout.EAST);

        // Right-side vertical buttons (hidden on small screens) - keep for familiarity but smaller
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new GridLayout(6, 1, 6, 6));
        rightPanel.setBorder(new EmptyBorder(12,12,12,12));
        rightPanel.setOpaque(false);
        rightPanel.add(new JLabel()); // spacer
        rightPanel.add(new JLabel());
        rightPanel.add(new JLabel());
        rightPanel.add(new JLabel());
        rightPanel.add(new JLabel());

        setLayout(new BorderLayout(8, 8));
        add(topCombined, BorderLayout.NORTH);
        add(tableScroll, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);

        // Status bar
        statusBar = new JLabel(" ");
        statusBar.setBorder(new EmptyBorder(6,10,6,10));
        statusBar.setOpaque(true);
        statusBar.setBackground(new Color(0xF5F5F5));
        add(statusBar, BorderLayout.SOUTH);

        // Event listeners
        addBtn.addActionListener(e -> onAdd());
        editBtn.addActionListener(e -> onEdit());
        delBtn.addActionListener(e -> onDelete());
        issueBtn.addActionListener(e -> onIssue());
        retBtn.addActionListener(e -> onReturn());
        refreshBtn.addActionListener(e -> refreshTable());
        searchBtn.addActionListener(e -> onSearch());
        availabilityFilter.addActionListener(e -> onSearch());

        // Double-click to edit
        table.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { if (e.getClickCount()==2) onEdit(); } });

        // selection listener to enable/disable buttons
        ListSelectionModel sel = table.getSelectionModel();
        sel.addListSelectionListener(e -> updateActionButtons());
        updateActionButtons();

        // initial load
        refreshTable();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);
    }

    private void updateActionButtons() {
        boolean has = table.getSelectedRow() != -1;
        editBtn.setEnabled(has); delBtn.setEnabled(has); issueBtn.setEnabled(has); retBtn.setEnabled(has);
        addBtn.setEnabled(true); refreshBtn.setEnabled(true);
    }

    private JButton createToolbarButton(String tooltip, Icon icon) {
        JButton b = new JButton(icon);
        b.setToolTipText(tooltip);
        b.setFocusPainted(false);
        b.setBorder(new RoundBorder());
        b.setOpaque(false);
        b.setBackground(new Color(0,0,0,0));
        b.setPreferredSize(new Dimension(44, 36));
        return b;
    }

    private void setPlaceholder(JTextField fld, String text) {
        fld.setText(text);
        fld.setForeground(Color.GRAY);
        fld.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { if (fld.getText().equals(text)) { fld.setText(""); fld.setForeground(Color.black); } }
            public void focusLost(FocusEvent e) { if (fld.getText().trim().isEmpty()) { fld.setText(text); fld.setForeground(Color.GRAY); } }
        });
    }

    // create a small rounded-square icon with a glyph
    private Icon createIcon(Color bg, char glyph) {
        int w=28,h=28; BufferedImage img = new BufferedImage(w,h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(bg);
        g.fillRoundRect(0,0,w,h,8,8);
        g.setColor(Color.white);
        g.setFont(new Font("Dialog", Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        String s = String.valueOf(glyph);
        int sw = fm.stringWidth(s);
        int sh = fm.getAscent();
        g.drawString(s, (w-sw)/2, (h+sh)/2 - 2);
        g.dispose();
        return new ImageIcon(img);
    }

    private void onAdd() {
        BookForm form = new BookForm(this, "Add Book", null);
        form.setVisible(true);
        Book b = form.getResult();
        if (b != null) {
            try { if (db.addBook(b)) showInfo("Book added."); else showErrorMessage("ISBN already exists."); refreshTable(); }
            catch (IOException ex) { showError(ex); }
        }
    }

    private void onEdit() {
        int row = table.getSelectedRow(); if (row == -1) { showInfo("Select a book to edit."); return; }
        String isbn = (String) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        Book cur = db.getBook(isbn);
        if (cur == null) { showInfo("Selected book not found."); refreshTable(); return; }
        BookForm form = new BookForm(this, "Edit Book", cur);
        form.setVisible(true);
        Book res = form.getResult();
        if (res != null) {
            try { if (db.updateBook(isbn, res.title, res.author)) showInfo("Book updated."); else showErrorMessage("Update failed."); refreshTable(); }
            catch (IOException ex) { showError(ex); }
        }
    }

    private void onDelete() {
        int row = table.getSelectedRow(); if (row == -1) { showInfo("Select a book to delete."); return; }
        String isbn = (String) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        int confirm = JOptionPane.showConfirmDialog(this, "Delete book ISBN: " + isbn + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try { if (db.deleteBook(isbn)) showInfo("Deleted."); else showErrorMessage("Delete failed."); refreshTable(); }
        catch (IOException ex) { showError(ex); }
    }

    private void onIssue() {
        int row = table.getSelectedRow(); if (row == -1) { showInfo("Select a book to issue."); return; }
        String isbn = (String) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        try { if (db.issueBook(isbn)) showInfo("Book issued."); else showErrorMessage("Issue failed (already issued or not found)."); refreshTable(); }
        catch (IOException ex) { showError(ex); }
    }

    private void onReturn() {
        int row = table.getSelectedRow(); if (row == -1) { showInfo("Select a book to return."); return; }
        String isbn = (String) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        try { if (db.returnBook(isbn)) showInfo("Book returned."); else showErrorMessage("Return failed (not issued or not found)."); refreshTable(); }
        catch (IOException ex) { showError(ex); }
    }

    private void onSearch() {
        String q = searchField.getText().trim();
        if (q.equals("Search books...")) q = "";
        String type = (String) searchTypeBox.getSelectedItem();
        boolean onlyAvailable = availabilityFilter.isSelected();
        List<Book> results = new ArrayList<>();
        if (q.isEmpty()) results = db.allBooks();
        else {
            switch (type) {
                case "Title": results = db.searchByTitle(q); break;
                case "Author": results = db.searchByAuthor(q); break;
                case "ISBN": {
                    Book b = db.getBook(q); if (b != null) results.add(b);
                } break;
            }
        }
        if (onlyAvailable) results.removeIf(book -> book.issued);
        populateTable(results);
    }

    private void refreshTable() {
        populateTable(db.allBooks());
    }

    private void populateTable(List<Book> list) {
        tableModel.setRowCount(0);
        for (Book b : list) tableModel.addRow(new Object[]{b.isbn, b.title, b.author, b.issued ? "Issued" : "Available"});
        statusBar.setText("Books: " + list.size() + "   (Total in DB: " + db.allBooks().size() + ")");
    }

    private void showError(Exception ex) { ex.printStackTrace(); showErrorMessage("Error: " + ex.getMessage()); }
    private void showInfo(String msg) { JOptionPane.showMessageDialog(this, msg); }
    private void showErrorMessage(String msg) { JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE); }

    // ----- Main -----
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { try { new LibraryGUI_Modernized().setVisible(true); } catch (IOException e) { JOptionPane.showMessageDialog(null, "Failed to start app: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); } });
    }

    // --------------------- Helper classes ---------------------
    static class AlternatingRowRenderer extends DefaultTableCellRenderer {
        private final Color even = Color.white;
        private final Color odd = new Color(0xFBFBFB);
        private final Color badgeBg = new Color(0x2E7D32);
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) c.setBackground((row % 2 == 0) ? even : odd);
            setBorder(new EmptyBorder(4,8,4,8));
            // status column - show badge
            if (column == 3 && value != null) {
                String s = value.toString();
                JLabel badge = new JLabel(s);
                badge.setOpaque(true);
                badge.setHorizontalAlignment(SwingConstants.CENTER);
                badge.setFont(badge.getFont().deriveFont(Font.BOLD));
                if (s.equalsIgnoreCase("Available")) { badge.setBackground(new Color(0xC8E6C9)); badge.setForeground(new Color(0x256029)); }
                else { badge.setBackground(new Color(0xFFE0B2)); badge.setForeground(new Color(0x8B5E00)); }
                badge.setBorder(new EmptyBorder(6,12,6,12));
                return badge;
            }
            return c;
        }
    }

    static class RoundBorder extends javax.swing.border.LineBorder {
        RoundBorder() { super(new Color(0,0,0,40), 1, true); }
    }

    static class Book {
        String isbn, title, author;
        boolean issued;
        Book(String isbn, String title, String author, boolean issued) { this.isbn = isbn; this.title = title; this.author = author; this.issued = issued; }
        @Override public String toString() { return isbn + "," + escape(title) + "," + escape(author) + "," + (issued?"1":"0"); }
        static Book fromCsv(String line) {
            String[] parts = splitCsv(line);
            if (parts.length < 4) return null;
            return new Book(parts[0], unescape(parts[1]), unescape(parts[2]), parts[3].equals("1"));
        }
        static String escape(String s) { return s.replace("\\","\\\\").replace("\n"," ").replace(",","\\,"); }
        static String unescape(String s) { StringBuilder out = new StringBuilder(); boolean esc=false; for (int i=0;i<s.length();i++){ char c=s.charAt(i); if (esc){ out.append(c); esc=false; } else if (c=='\\') esc=true; else out.append(c);} return out.toString(); }
        static String[] splitCsv(String line) {
            List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder(); boolean esc = false;
            for (int i=0;i<line.length();i++){ char c=line.charAt(i); if (esc){ cur.append(c); esc=false; } else if (c=='\\') esc=true; else if (c==','){ out.add(cur.toString()); cur=new StringBuilder(); } else cur.append(c); }
            out.add(cur.toString()); return out.toArray(new String[0]);
        }
    }

    static class Database {
        private final File file; private final Map<String, Book> books = new LinkedHashMap<>();
        Database(String filename) throws IOException { file = new File(filename); if (!file.exists()) file.createNewFile(); load(); }
        private void load() throws IOException { books.clear(); try (BufferedReader br = new BufferedReader(new FileReader(file))) { String line; while ((line = br.readLine()) != null) { Book b = Book.fromCsv(line.trim()); if (b != null) books.put(b.isbn, b); } } }
        private void save() throws IOException { try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, false))) { for (Book b : books.values()) { bw.write(b.toString()); bw.newLine(); } } }
        public synchronized boolean addBook(Book b) throws IOException { if (books.containsKey(b.isbn)) return false; books.put(b.isbn,b); save(); return true; }
        public synchronized boolean updateBook(String isbn, String title, String author) throws IOException { Book b = books.get(isbn); if (b==null) return false; b.title = title; b.author = author; save(); return true; }
        public synchronized boolean deleteBook(String isbn) throws IOException { if (books.remove(isbn)==null) return false; save(); return true; }
        public synchronized Book getBook(String isbn) { return books.get(isbn); }
        public synchronized List<Book> searchByTitle(String s) { List<Book> res=new ArrayList<>(); for (Book b:books.values()) if (b.title.toLowerCase().contains(s.toLowerCase())) res.add(b); return res; }
        public synchronized List<Book> searchByAuthor(String s) { List<Book> res=new ArrayList<>(); for (Book b:books.values()) if (b.author.toLowerCase().contains(s.toLowerCase())) res.add(b); return res; }
        public synchronized List<Book> allBooks() { return new ArrayList<>(books.values()); }
        public synchronized boolean issueBook(String isbn) throws IOException { Book b=books.get(isbn); if (b==null || b.issued) return false; b.issued=true; save(); return true; }
        public synchronized boolean returnBook(String isbn) throws IOException { Book b=books.get(isbn); if (b==null || !b.issued) return false; b.issued=false; save(); return true; }
    }

    // Modal dialog for adding/editing a book (same as before but slightly styled)
    static class BookForm extends JDialog {
        private JTextField isbnField, titleField, authorField;
        private final JButton okBtn, cancelBtn;
        private Book result = null;
        BookForm(Frame owner, String title, Book existing) {
            super(owner, title, true);
            isbnField = new JTextField(20); titleField = new JTextField(30); authorField = new JTextField(30);
            okBtn = new JButton("OK"); cancelBtn = new JButton("Cancel");
            if (existing != null) { isbnField.setText(existing.isbn); isbnField.setEditable(false); titleField.setText(existing.title); authorField.setText(existing.author); }
            JPanel p = new JPanel(new GridBagLayout()); p.setBorder(new EmptyBorder(12,12,12,12));
            GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(6,6,6,6);
            c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.WEST; p.add(new JLabel("ISBN:"), c);
            c.gridx = 1; p.add(isbnField, c);
            c.gridx = 0; c.gridy = 1; p.add(new JLabel("Title:"), c);
            c.gridx = 1; p.add(titleField, c);
            c.gridx = 0; c.gridy = 2; p.add(new JLabel("Author:"), c);
            c.gridx = 1; p.add(authorField, c);
            JPanel btns = new JPanel(); btns.add(okBtn); btns.add(cancelBtn);
            c.gridx = 0; c.gridy = 3; c.gridwidth = 2; p.add(btns, c);
            setContentPane(p); pack(); setLocationRelativeTo(owner);
            okBtn.addActionListener(e -> onOK()); cancelBtn.addActionListener(e -> { result=null; setVisible(false); });
        }
        private void onOK() { String isbn = isbnField.getText().trim(); String title = titleField.getText().trim(); String author = authorField.getText().trim(); if (isbn.isEmpty()||title.isEmpty()||author.isEmpty()) { JOptionPane.showMessageDialog(this, "All fields required."); return; } result = new Book(isbn, title, author, false); setVisible(false); }
        Book getResult() { return result; }
    }
}
