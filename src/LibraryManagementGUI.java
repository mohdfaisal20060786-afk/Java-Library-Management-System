
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class LibraryManagementGUI extends JFrame {

    private JTable bookTable, memberTable, issueTable;

    private DefaultTableModel bookModel, memberModel, issueModel;

    private JTextField titleField, authorField, categoryField, quantityField;
    private JTextField memberNameField, emailField, phoneField;
    private JTextField issueBookIdField, issueMemberIdField, returnIssueIdField;

    private int selectedBookId = -1;

    public LibraryManagementGUI() {

        setTitle("Library Management System");
        setSize(1000, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JLabel heading = new JLabel(
            "LIBRARY MANAGEMENT SYSTEM",
            SwingConstants.CENTER
        );

        heading.setFont(new Font("Arial", Font.BOLD, 25));
        heading.setBorder(BorderFactory.createEmptyBorder(15, 5, 15, 5));

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Books", createBooksPanel());
        tabs.addTab("Members", createMembersPanel());
        tabs.addTab("Issue / Return", createIssuePanel());

        add(heading, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        refreshBooks();
        refreshMembers();
        refreshIssues();

        setVisible(true);
    }

    private JPanel createBooksPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(2, 4, 8, 8));

        titleField = new JTextField();
        authorField = new JTextField();
        categoryField = new JTextField();
        quantityField = new JTextField();

        form.add(new JLabel("Book Title"));
        form.add(new JLabel("Author"));
        form.add(new JLabel("Category"));
        form.add(new JLabel("Quantity"));

        form.add(titleField);
        form.add(authorField);
        form.add(categoryField);
        form.add(quantityField);

        JPanel buttons = new JPanel(new FlowLayout());

        JButton addButton = new JButton("Add Book");
        JButton updateButton = new JButton("Update Book");
        JButton deleteButton = new JButton("Delete Book");
        JButton searchButton = new JButton("Search");
        JButton refreshButton = new JButton("Show All");

        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(searchButton);
        buttons.add(refreshButton);

        bookModel = new DefaultTableModel(
            new String[]{"ID", "Title", "Author", "Category", "Quantity", "Available"},
            0
        );

        bookTable = new JTable(bookModel);

        bookTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        bookTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() &&
                bookTable.getSelectedRow() != -1) {

                int row = bookTable.getSelectedRow();

                selectedBookId = Integer.parseInt(
                    bookModel.getValueAt(row, 0).toString()
                );

                titleField.setText(bookModel.getValueAt(row, 1).toString());
                authorField.setText(bookModel.getValueAt(row, 2).toString());
                categoryField.setText(bookModel.getValueAt(row, 3).toString());
                quantityField.setText(bookModel.getValueAt(row, 4).toString());
            }
        });

        addButton.addActionListener(e -> addBook());
        updateButton.addActionListener(e -> updateBook());
        deleteButton.addActionListener(e -> deleteBook());
        searchButton.addActionListener(e -> searchBook());
        refreshButton.addActionListener(e -> refreshBooks());

        JPanel top = new JPanel(new BorderLayout(5, 5));
        top.add(form, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(bookTable), BorderLayout.CENTER);

        return panel;
    }

    private void addBook() {

        try {
            String title = titleField.getText().trim();
            String author = authorField.getText().trim();
            String category = categoryField.getText().trim();
            int quantity = Integer.parseInt(quantityField.getText().trim());

            if (title.isEmpty() || author.isEmpty() || quantity <= 0) {
                JOptionPane.showMessageDialog(this,
                    "Enter valid book details and quantity.");
                return;
            }

            String sql = "INSERT INTO books " +
                "(title, author, category, quantity, available) " +
                "VALUES (?, ?, ?, ?, ?)";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, title);
                ps.setString(2, author);
                ps.setString(3, category);
                ps.setInt(4, quantity);
                ps.setInt(5, quantity);

                ps.executeUpdate();

                JOptionPane.showMessageDialog(this, "Book added successfully!");
                clearBookFields();
                refreshBooks();
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity must be a number.");
        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private void updateBook() {

        if (selectedBookId == -1) {
            JOptionPane.showMessageDialog(this, "Select a book first.");
            return;
        }

        try {
            int newQuantity = Integer.parseInt(quantityField.getText().trim());

            String checkSql =
                "SELECT quantity, available FROM books WHERE book_id=?";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement check = con.prepareStatement(checkSql)) {

                check.setInt(1, selectedBookId);

                try (ResultSet rs = check.executeQuery()) {

                    if (!rs.next()) return;

                    int oldQuantity = rs.getInt("quantity");
                    int oldAvailable = rs.getInt("available");

                    int issued = oldQuantity - oldAvailable;

                    if (newQuantity < issued || newQuantity <= 0) {
                        JOptionPane.showMessageDialog(this,
                            "Quantity cannot be less than issued books.");
                        return;
                    }

                    String sql = "UPDATE books SET title=?, author=?, " +
                        "category=?, quantity=?, available=? WHERE book_id=?";

                    try (PreparedStatement ps = con.prepareStatement(sql)) {

                        ps.setString(1, titleField.getText().trim());
                        ps.setString(2, authorField.getText().trim());
                        ps.setString(3, categoryField.getText().trim());
                        ps.setInt(4, newQuantity);
                        ps.setInt(5, oldAvailable + newQuantity - oldQuantity);
                        ps.setInt(6, selectedBookId);

                        ps.executeUpdate();
                    }
                }
            }

            JOptionPane.showMessageDialog(this, "Book updated successfully!");
            clearBookFields();
            refreshBooks();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter valid quantity.");
        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private void deleteBook() {

        if (selectedBookId == -1) {
            JOptionPane.showMessageDialog(this, "Select a book first.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to delete this book?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION
        );

        if (choice != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM books WHERE book_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, selectedBookId);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Book deleted successfully!");

            clearBookFields();
            refreshBooks();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Cannot delete this book if it has issue history.");
        }
    }

    private void searchBook() {

        String search = titleField.getText().trim();

        bookModel.setRowCount(0);

        String sql = "SELECT * FROM books WHERE title LIKE ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, "%" + search + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bookModel.addRow(new Object[]{
                        rs.getInt("book_id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getString("category"),
                        rs.getInt("quantity"),
                        rs.getInt("available")
                    });
                }
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private void refreshBooks() {

        if (bookModel == null) return;

        bookModel.setRowCount(0);

        String sql = "SELECT * FROM books ORDER BY book_id";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                bookModel.addRow(new Object[]{
                    rs.getInt("book_id"),
                    rs.getString("title"),
                    rs.getString("author"),
                    rs.getString("category"),
                    rs.getInt("quantity"),
                    rs.getInt("available")
                });
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private JPanel createMembersPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(2, 3, 8, 8));

        memberNameField = new JTextField();
        emailField = new JTextField();
        phoneField = new JTextField();

        form.add(new JLabel("Member Name"));
        form.add(new JLabel("Email"));
        form.add(new JLabel("Phone"));

        form.add(memberNameField);
        form.add(emailField);
        form.add(phoneField);

        JButton addButton = new JButton("Register Member");
        JButton refreshButton = new JButton("Show Members");

        JPanel buttons = new JPanel();
        buttons.add(addButton);
        buttons.add(refreshButton);

        memberModel = new DefaultTableModel(
            new String[]{"Member ID", "Name", "Email", "Phone"}, 0
        );

        memberTable = new JTable(memberModel);

        addButton.addActionListener(e -> addMember());
        refreshButton.addActionListener(e -> refreshMembers());

        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(memberTable), BorderLayout.CENTER);

        return panel;
    }

    private void addMember() {

        String name = memberNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter member name.");
            return;
        }

        String sql = "INSERT INTO members (name, email, phone) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);

            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Member registered!");

            memberNameField.setText("");
            emailField.setText("");
            phoneField.setText("");

            refreshMembers();

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private void refreshMembers() {

        if (memberModel == null) return;

        memberModel.setRowCount(0);

        String sql = "SELECT * FROM members ORDER BY member_id";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                memberModel.addRow(new Object[]{
                    rs.getInt("member_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("phone")
                });
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private JPanel createIssuePanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel issueForm = new JPanel(new GridLayout(2, 2, 8, 8));

        issueBookIdField = new JTextField();
        issueMemberIdField = new JTextField();

        issueForm.add(new JLabel("Book ID"));
        issueForm.add(new JLabel("Member ID"));

        issueForm.add(issueBookIdField);
        issueForm.add(issueMemberIdField);

        JButton issueButton = new JButton("Issue Book");

        JPanel returnForm = new JPanel(new GridLayout(1, 2, 8, 8));

        returnIssueIdField = new JTextField();

        returnForm.add(new JLabel("Issue ID"));
        returnForm.add(returnIssueIdField);

        JButton returnButton = new JButton("Return Book");

        JPanel controls = new JPanel(new GridLayout(1, 2, 10, 10));

        JPanel issuePanel = new JPanel(new BorderLayout(5, 5));
        issuePanel.setBorder(BorderFactory.createTitledBorder("Issue Book"));
        issuePanel.add(issueForm, BorderLayout.CENTER);
        issuePanel.add(issueButton, BorderLayout.SOUTH);

        JPanel returnPanel = new JPanel(new BorderLayout(5, 5));
        returnPanel.setBorder(BorderFactory.createTitledBorder("Return Book"));
        returnPanel.add(returnForm, BorderLayout.CENTER);
        returnPanel.add(returnButton, BorderLayout.SOUTH);

        controls.add(issuePanel);
        controls.add(returnPanel);

        issueModel = new DefaultTableModel(
            new String[]{"Issue ID", "Book ID", "Member ID",
                         "Issue Date", "Due Date", "Return Date", "Status"},
            0
        );

        issueTable = new JTable(issueModel);

        JButton refreshButton = new JButton("Refresh History");

        issueButton.addActionListener(e -> issueBook());
        returnButton.addActionListener(e -> returnBook());
        refreshButton.addActionListener(e -> refreshIssues());

        JPanel top = new JPanel(new BorderLayout(5, 5));
        top.add(controls, BorderLayout.CENTER);
        top.add(refreshButton, BorderLayout.SOUTH);

        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(issueTable), BorderLayout.CENTER);

        return panel;
    }

    private void issueBook() {

        try {
            int bookId = Integer.parseInt(issueBookIdField.getText().trim());
            int memberId = Integer.parseInt(issueMemberIdField.getText().trim());

            try (Connection con = DBConnection.getConnection()) {

                con.setAutoCommit(false);

                try {
                    String checkBook =
                        "SELECT available FROM books WHERE book_id=? FOR UPDATE";

                    try (PreparedStatement ps = con.prepareStatement(checkBook)) {

                        ps.setInt(1, bookId);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next() || rs.getInt("available") <= 0) {
                                throw new SQLException("Book not available.");
                            }
                        }
                    }

                    String checkMember =
                        "SELECT member_id FROM members WHERE member_id=?";

                    try (PreparedStatement ps = con.prepareStatement(checkMember)) {

                        ps.setInt(1, memberId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Member not found.");
                            }
                        }
                    }

                    String insert = "INSERT INTO issue_records " +
                        "(book_id, member_id, issue_date, due_date, status) " +
                        "VALUES (?, ?, ?, ?, 'Issued')";

                    try (PreparedStatement ps = con.prepareStatement(insert)) {

                        ps.setInt(1, bookId);
                        ps.setInt(2, memberId);
                        ps.setDate(3, Date.valueOf(LocalDate.now()));
                        ps.setDate(4, Date.valueOf(LocalDate.now().plusDays(14)));

                        ps.executeUpdate();
                    }

                    String update =
                        "UPDATE books SET available=available-1 WHERE book_id=?";

                    try (PreparedStatement ps = con.prepareStatement(update)) {
                        ps.setInt(1, bookId);
                        ps.executeUpdate();
                    }

                    con.commit();

                    JOptionPane.showMessageDialog(this,
                        "Book issued successfully! Due date: " +
                        LocalDate.now().plusDays(14));

                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(true);
                }
            }

            refreshBooks();
            refreshIssues();

            issueBookIdField.setText("");
            issueMemberIdField.setText("");

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter valid Book ID and Member ID.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void returnBook() {

        try {
            int issueId = Integer.parseInt(returnIssueIdField.getText().trim());

            try (Connection con = DBConnection.getConnection()) {

                con.setAutoCommit(false);

                try {
                    String find = "SELECT book_id FROM issue_records " +
                        "WHERE issue_id=? AND status='Issued' FOR UPDATE";

                    int bookId;

                    try (PreparedStatement ps = con.prepareStatement(find)) {

                        ps.setInt(1, issueId);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next()) {
                                throw new SQLException(
                                    "Active issue record not found."
                                );
                            }

                            bookId = rs.getInt("book_id");
                        }
                    }

                    String updateIssue = "UPDATE issue_records SET " +
                        "return_date=?, status='Returned' WHERE issue_id=?";

                    try (PreparedStatement ps = con.prepareStatement(updateIssue)) {

                        ps.setDate(1, Date.valueOf(LocalDate.now()));
                        ps.setInt(2, issueId);
                        ps.executeUpdate();
                    }

                    String updateBook =
                        "UPDATE books SET available=available+1 WHERE book_id=?";

                    try (PreparedStatement ps = con.prepareStatement(updateBook)) {
                        ps.setInt(1, bookId);
                        ps.executeUpdate();
                    }

                    con.commit();

                    JOptionPane.showMessageDialog(this,
                        "Book returned successfully!");

                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(true);
                }
            }

            returnIssueIdField.setText("");
            refreshBooks();
            refreshIssues();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid Issue ID.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void refreshIssues() {

        if (issueModel == null) return;

        issueModel.setRowCount(0);

        String sql = "SELECT * FROM issue_records ORDER BY issue_id DESC";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                issueModel.addRow(new Object[]{
                    rs.getInt("issue_id"),
                    rs.getInt("book_id"),
                    rs.getInt("member_id"),
                    rs.getDate("issue_date"),
                    rs.getDate("due_date"),
                    rs.getDate("return_date"),
                    rs.getString("status")
                });
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private void clearBookFields() {

        titleField.setText("");
        authorField.setText("");
        categoryField.setText("");
        quantityField.setText("");

        selectedBookId = -1;
        bookTable.clearSelection();
    }

    private void showError(Exception ex) {
        JOptionPane.showMessageDialog(
            this,
            ex.getMessage(),
            "Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}
