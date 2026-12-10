
/**
 * @Author: Your name
 * @Date:   2026-12-10 08:33:15
 * @Last Modified by:   Your name
 * @Last Modified time: 2026-12-10 09:23:16
 */
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AssetWiseApp extends JFrame {
    private final AssetManager assetManager;
    private final Map<String, String> officerCredentials = new HashMap<>();
    private String signedInOfficer = null;

    private JLabel roleStatusLabel;
    private JButton loginLogoutBtn;
    private JPanel managementPanel;
    private JTextField searchField;
    private JComboBox<String> statusFilterBox;
    private DefaultTableModel tableModel;
    private JTable assetTable;

    public AssetWiseApp(AssetManager assetManager) {
        this.assetManager = assetManager;
        loadUsers(Paths.get("users.csv"));
        initUI();
        refreshTable();
    }

    private void loadUsers(Path userCsv) {
        // 內建一組預設幹部帳密，同時讀取 users.csv
        officerCredentials.put("admin", "admin123");
        if (!Files.exists(userCsv))
            return;
        try (BufferedReader br = Files.newBufferedReader(userCsv, StandardCharsets.UTF_8)) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 6) {
                    officerCredentials.put(parts[1].trim(), parts[5].trim());
                    officerCredentials.put(parts[0].trim(), parts[5].trim());
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void initUI() {
        setTitle("AssetWise — Club Asset Management System (UC-01 Manage Assets)");
        setSize(1020, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // 頂部導覽與身分狀態列
        JPanel topBar = new JPanel(new BorderLayout(10, 10));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 12, 5, 12));
        topBar.setBackground(new Color(32, 80, 119));

        JLabel titleLabel = new JLabel("AssetWise 社團資產清冊管理系統");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        topBar.add(titleLabel, BorderLayout.WEST);

        JPanel authPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        authPanel.setOpaque(false);
        roleStatusLabel = new JLabel("Current Role: Club Member (Browse Only)");
        roleStatusLabel.setForeground(Color.WHITE);
        roleStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        loginLogoutBtn = new JButton("Club Officer Log In");
        loginLogoutBtn.addActionListener(e -> handleLoginLogout());

        authPanel.add(roleStatusLabel);
        authPanel.add(loginLogoutBtn);
        topBar.add(authPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 中央搜尋列 ＋ 資產清冊表格
        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterPanel.add(new JLabel("Search (ID / Name / Category):"));
        searchField = new JTextField(20);
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                refreshTable();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                refreshTable();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                refreshTable();
            }
        });
        filterPanel.add(searchField);

        filterPanel.add(new JLabel("Status:"));
        statusFilterBox = new JComboBox<>(new String[] { "All", "Available", "Borrowed", "Low Stock", "Retired" });
        statusFilterBox.addActionListener(e -> refreshTable());
        filterPanel.add(statusFilterBox);

        JButton detailBtn = new JButton("View Details & Valuation");
        detailBtn.addActionListener(e -> handleViewDetailsAndValuation());
        filterPanel.add(detailBtn);

        centerPanel.add(filterPanel, BorderLayout.NORTH);

        String[] columns = {
                "Asset ID", "Asset Name", "Category", "Status",
                "Qty", "Assignee", "Location", "Original Price", "Purchase Date", "Expiry Date"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        assetTable = new JTable(tableModel);
        assetTable.setRowHeight(26);
        assetTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        centerPanel.add(new JScrollPane(assetTable), BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        // 底部管理操作列（對應 UC-01 Manage Assets）
        managementPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        managementPanel.setBorder(BorderFactory.createTitledBorder("UC-01 Manage Assets Operations (Club Officer Only)"));

        JButton addBtn = new JButton("+ Add Asset (S-1)");
        JButton editBtn = new JButton("Edit / Retire Asset (S-2)");
        JButton deleteBtn = new JButton("Delete Erroneous Record (S-3)");

        addBtn.addActionListener(e -> handleAddAsset());
        editBtn.addActionListener(e -> handleEditAsset());
        deleteBtn.addActionListener(e -> handleDeleteAsset());

        managementPanel.add(addBtn);
        managementPanel.add(editBtn);
        managementPanel.add(deleteBtn);
        add(managementPanel, BorderLayout.SOUTH);

        updateRoleUI();
    }

    private void updateRoleUI() {
        boolean isOfficer = (signedInOfficer != null);
        if (isOfficer) {
            roleStatusLabel.setText("Current Role: Club Officer (" + signedInOfficer + ")");
            loginLogoutBtn.setText("Log Out (Leave Management)");
        } else {
            roleStatusLabel.setText("Current Role: Club Member (Read-Only)");
            loginLogoutBtn.setText("Club Officer Log In");
        }
        managementPanel.setVisible(isOfficer);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    private boolean verifyOfficerSignedIn() {
        if (signedInOfficer == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Access Denied: You are not signed in as a Club Officer.\nPlease log in as a Club Officer to manage assets.",
                    "2a1: Login Required",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void handleLoginLogout() {
        if (signedInOfficer != null) {
            signedInOfficer = null;
            updateRoleUI();
            JOptionPane.showMessageDialog(this, "Left Asset Management. Switched to Club Member view.");
            return;
        }

        JTextField userField = new JTextField("ds0w0");
        JPasswordField passField = new JPasswordField("113403520");
        JPanel panel = new JPanel(new GridLayout(2, 2, 6, 6));
        panel.add(new JLabel("Officer Username / ID:"));
        panel.add(userField);
        panel.add(new JLabel("Password:"));
        panel.add(passField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Club Officer Sign In", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword()).trim();
            if (officerCredentials.containsKey(user) && officerCredentials.get(user).equals(pass)) {
                signedInOfficer = user;
                updateRoleUI();
                JOptionPane.showMessageDialog(this, "Signed in as Club Officer: " + signedInOfficer);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid credentials.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void refreshTable() {
        String keyword = searchField.getText().trim().toLowerCase();
        String statusFilter = (String) statusFilterBox.getSelectedItem();
        tableModel.setRowCount(0);

        for (Asset a : assetManager.getAssets()) {
            boolean matchesKeyword = keyword.isEmpty()
                    || a.getAssetId().toLowerCase().contains(keyword)
                    || a.getAssetName().toLowerCase().contains(keyword)
                    || a.getCategory().toLowerCase().contains(keyword);
            boolean matchesStatus = "All".equals(statusFilter) || a.getStatus().equals(statusFilter);

            if (matchesKeyword && matchesStatus) {
                tableModel.addRow(new Object[] {
                        a.getAssetId(),
                        a.getAssetName(),
                        a.getCategory(),
                        a.getStatus(),
                        a.getQuantity() == null ? "" : a.getQuantity(),
                        a.getAssignee(),
                        a.getLocation(),
                        a.getOriginalPrice() == null ? "" : a.getOriginalPrice(),
                        a.getPurchaseDate() == null ? "" : a.getPurchaseDate(),
                        a.getExpiryDate() == null ? "" : a.getExpiryDate()
                });
            }
        }
    }

    private Asset getSelectedAsset() {
        int row = assetTable.getSelectedRow();
        if (row < 0)
            return null;
        String id = (String) tableModel.getValueAt(row, 0);
        for (Asset a : assetManager.getAssets()) {
            if (a.getAssetId().equals(id))
                return a;
        }
        return null;
    }

    // S-1: Add Asset
    private void handleAddAsset() {
        if (!verifyOfficerSignedIn())
            return;

        JTextField idField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField categoryField = new JTextField();
        JComboBox<String> statusBox = new JComboBox<>(
                new String[] { "(Default: Available)", "Available", "Borrowed", "Low Stock", "Retired" });
        JTextField qtyField = new JTextField();
        JTextField assigneeField = new JTextField();
        JTextField locationField = new JTextField();
        JTextField priceField = new JTextField();
        JTextField dateField = new JTextField(LocalDate.now().toString());
        JTextField expiryField = new JTextField();

        JPanel form = buildAssetForm(idField, nameField, categoryField, statusBox, qtyField, assigneeField,
                locationField, priceField, dateField, expiryField);
        int res = JOptionPane.showConfirmDialog(this, form, "S-1: Add New Asset", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION)
            return;

        try {
            String rawStatus = (String) statusBox.getSelectedItem();
            String status = "(Default: Available)".equals(rawStatus) ? null : rawStatus;
            Integer qty = qtyField.getText().trim().isEmpty() ? null : Integer.parseInt(qtyField.getText().trim());
            BigDecimal price = priceField.getText().trim().isEmpty() ? null
                    : new BigDecimal(priceField.getText().trim());
            LocalDate date = parseOptionalDate(dateField, "Purchase Date");

            Asset newAsset = new Asset(
                    idField.getText().trim(),
                    nameField.getText().trim(),
                    categoryField.getText().trim(),
                    status,
                    qty,
                    assigneeField.getText().trim(),
                    locationField.getText().trim(),
                    price,
                    date,
                    parseOptionalDate(expiryField, "Expiry Date"));

            boolean ok = assetManager.addAsset(newAsset);
            if (ok) {
                refreshTable();
                JOptionPane.showMessageDialog(this, "Asset added and saved to CSV successfully.");
            } else {
                JOptionPane.showMessageDialog(this, assetManager.getLastErrorMessage(), "Operation Blocked",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Quantity must be an integer and Original Price must be a valid number.", "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // S-2: Edit Asset (對齊 Sequence Diagram: getAssetDetails -> updateStatus ->
    // editAsset)
    private void handleEditAsset() {
        if (!verifyOfficerSignedIn())
            return;

        Asset selected = getSelectedAsset();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select an asset from the list first.");
            return;
        }

        Asset detailsCopy = selected.getAssetDetails();

        JTextField idField = new JTextField(detailsCopy.getAssetId());
        idField.setEditable(false); // Asset ID {readOnly}
        idField.setBackground(new Color(235, 235, 235));

        JTextField nameField = new JTextField(detailsCopy.getAssetName());
        JTextField categoryField = new JTextField(detailsCopy.getCategory());
        JComboBox<String> statusBox = new JComboBox<>(new String[] { "Available", "Borrowed", "Low Stock", "Retired" });
        statusBox.setSelectedItem(detailsCopy.getStatus());
        JTextField qtyField = new JTextField(
                detailsCopy.getQuantity() == null ? "" : detailsCopy.getQuantity().toString());
        JTextField assigneeField = new JTextField(detailsCopy.getAssignee());
        JTextField locationField = new JTextField(detailsCopy.getLocation());
        JTextField priceField = new JTextField(
                detailsCopy.getOriginalPrice() == null ? "" : detailsCopy.getOriginalPrice().toPlainString());
        JTextField dateField = new JTextField(
                detailsCopy.getPurchaseDate() == null ? "" : detailsCopy.getPurchaseDate().toString());
        JTextField expiryField = new JTextField(
                detailsCopy.getExpiryDate() == null ? "" : detailsCopy.getExpiryDate().toString());

        JPanel form = buildAssetForm(idField, nameField, categoryField, statusBox, qtyField, assigneeField,
                locationField, priceField, dateField, expiryField);
        int res = JOptionPane.showConfirmDialog(this, form, "S-2: Edit Asset (ID Read-Only)",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION)
            return;

        try {
            String newStatus = (String) statusBox.getSelectedItem();
            Integer qty = qtyField.getText().trim().isEmpty() ? null : Integer.parseInt(qtyField.getText().trim());
            BigDecimal price = priceField.getText().trim().isEmpty() ? null
                    : new BigDecimal(priceField.getText().trim());
            LocalDate date = parseOptionalDate(dateField, "Purchase Date");

            Asset updatedDetails = new Asset(
                    detailsCopy.getAssetId(),
                    nameField.getText().trim(),
                    categoryField.getText().trim(),
                    newStatus,
                    qty,
                    assigneeField.getText().trim(),
                    locationField.getText().trim(),
                    price,
                    date,
                    parseOptionalDate(expiryField, "Expiry Date"));
            updatedDetails.updateStatus(newStatus);

            boolean ok = assetManager.editAsset(detailsCopy.getAssetId(), updatedDetails);
            if (ok) {
                refreshTable();
                JOptionPane.showMessageDialog(this, "Asset updated (" + newStatus + ") and saved to CSV.");
            } else {
                JOptionPane.showMessageDialog(this, assetManager.getLastErrorMessage(), "Operation Blocked",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Quantity must be an integer and Original Price must be a valid number.", "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // S-3: Delete Asset
    private void handleDeleteAsset() {
        if (!verifyOfficerSignedIn())
            return;

        Asset selected = getSelectedAsset();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select an erroneous record to delete.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this erroneous record?\n\nAsset ID: "
                        + selected.getAssetId() + "\nAsset Name: " + selected.getAssetName(),
                "S-3: Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            // S-3, 3a1: Deletion Cancelled -> 回資產清單
            return;
        }

        boolean ok = assetManager.deleteAsset(selected);
        if (ok) {
            refreshTable();
            JOptionPane.showMessageDialog(this, "Erroneous asset record deleted and CSV updated.");
        } else {
            JOptionPane.showMessageDialog(this, assetManager.getLastErrorMessage(), "Save Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // 輔助用例：View Asset Details & Estimate Residual Value
    private void handleViewDetailsAndValuation() {
        Asset selected = getSelectedAsset();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select an asset to view details.");
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("Asset ID: ").append(selected.getAssetId()).append("\n")
                .append("Asset Name: ").append(selected.getAssetName()).append("\n")
                .append("Category: ").append(selected.getCategory()).append("\n")
                .append("Status: ").append(selected.getStatus()).append("\n")
                .append("Quantity: ").append(selected.getQuantity() == null ? "N/A" : selected.getQuantity())
                .append("\n")
                .append("Assignee: ").append(selected.getAssignee()).append("\n")
                .append("Location: ").append(selected.getLocation()).append("\n")
                .append("Original Price: ")
                .append(selected.getOriginalPrice() == null ? "N/A" : "$" + selected.getOriginalPrice()).append("\n")
                .append("Purchase Date: ")
                .append(selected.getPurchaseDate() == null ? "N/A" : selected.getPurchaseDate()).append("\n")
                .append("Expiry Date: ").append(selected.getExpiryDate() == null ? "N/A" : selected.getExpiryDate())
                .append("\n");

        if (selected.getOriginalPrice() != null && selected.getPurchaseDate() != null) {
            long years = Math.max(0,
                    java.time.temporal.ChronoUnit.YEARS.between(selected.getPurchaseDate(), LocalDate.now()));
            BigDecimal rate = new BigDecimal("0.15"); // 每年 15% 折舊參考
            BigDecimal factor = BigDecimal.ONE.subtract(rate.multiply(BigDecimal.valueOf(years)));
            if (factor.compareTo(new BigDecimal("0.10")) < 0) {
                factor = new BigDecimal("0.10"); // 最低 10% 殘值
            }
            BigDecimal estValue = selected.getOriginalPrice().multiply(factor).setScale(0, RoundingMode.HALF_UP);
            info.append("\n--- Residual Value Reference ---\n")
                    .append("Age: ").append(years).append(" year(s)\n")
                    .append("Estimated Residual Value (min 10% floor): $").append(estValue);
        }

        JOptionPane.showMessageDialog(this, info.toString(), "Asset Details & Valuation",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private static LocalDate parseOptionalDate(JTextField field, String label) {
        String value = field.getText().trim();
        if (value.isEmpty())
            return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new DateTimeParseException(label + " must be a valid date (YYYY-MM-DD).", value, 0);
        }
    }

    private JPanel buildAssetForm(JTextField id, JTextField name, JTextField cat, JComboBox<String> status,
            JTextField qty, JTextField assignee, JTextField loc, JTextField price, JTextField date, JTextField expiry) {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 6));
        p.add(new JLabel("Asset ID * :"));
        p.add(id);
        p.add(new JLabel("Asset Name * :"));
        p.add(name);
        p.add(new JLabel("Category * :"));
        p.add(cat);
        p.add(new JLabel("Status:"));
        p.add(status);
        p.add(new JLabel("Quantity (positive int):"));
        p.add(qty);
        p.add(new JLabel("Assignee:"));
        p.add(assignee);
        p.add(new JLabel("Location:"));
        p.add(loc);
        p.add(new JLabel("Original Price (>= 0):"));
        p.add(price);
        p.add(new JLabel("Purchase Date (YYYY-MM-DD):"));
        p.add(date);
        p.add(new JLabel("Expiry Date (Borrowed only, YYYY-MM-DD):"));
        p.add(expiry);
        return p;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            AssetDataFile dataFile = new AssetDataFile(Paths.get("assets.csv"));
            AssetManager manager = new AssetManager(dataFile);
            new AssetWiseApp(manager).setVisible(true);
        });
    }
}