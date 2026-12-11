
/**
 * @Author: Your name
 * @Date:   2026-12-10 08:33:15
 * @Last Modified by:   Your name
 * @Last Modified time: 2026-12-10 09:26:27
 */
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Asset {
    public static final List<String> VALID_STATUSES = Arrays.asList(
            "Available", "Borrowed", "Low Stock", "Retired");

    private final String assetId; // {readOnly}
    private String assetName;
    private String category;
    private String status;
    private Integer quantity;
    private String assignee;
    String location;
    BigDecimal originalPrice;
    private LocalDate purchaseDate;
    private LocalDate expiryDate;

    public Asset(String assetId, String assetName, String category, String status,
            Integer quantity, String assignee, String location,
            BigDecimal originalPrice, LocalDate purchaseDate) {
        this(assetId, assetName, category, status, quantity, assignee, location, originalPrice, purchaseDate, null);
    }

    public Asset(String assetId, String assetName, String category, String status,
                 Integer quantity, String assignee, String location,
                 BigDecimal originalPrice, LocalDate purchaseDate, LocalDate expiryDate) {
        this.assetId = assetId;
        this.assetName = assetName;
        this.category = category;
        this.status = status;
        this.quantity = quantity;
        this.assignee = assignee;
        this.location = location;
        this.originalPrice = originalPrice;
        this.purchaseDate = purchaseDate;
        this.expiryDate = expiryDate;
    }

    public String getAssetId() {
        return assetId;
    }

    public String getAssetName() {
        return assetName;
    }

    public String getCategory() {
        return category;
    }

    public String getStatus() {
        return status;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getAssignee() {
        return assignee;
    }

    public String getLocation() {
        return location;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    // 對應 Sequence Diagram: <<create>> copy details : Asset
    public Asset getAssetDetails() {
        return new Asset(
                this.assetId,
                this.assetName,
                this.category,
                this.status, this.quantity,
                this.assignee,
                this.location,
                this.originalPrice,
                this.purchaseDate,
                this.expiryDate);
    }

    public void updateDetails(Asset details) {
        if (details == null)
            return;
        this.assetName = details.getAssetName();
        this.category = details.getCategory();
        if (details.getStatus() != null && !details.getStatus().trim().isEmpty()) {
            this.status = details.getStatus();
        }
        this.quantity = details.getQuantity();
        this.assignee = details.getAssignee();
        this.location = details.getLocation();
        this.originalPrice = details.getOriginalPrice();
        this.purchaseDate = details.getPurchaseDate();
        this.expiryDate = details.getExpiryDate();
    }

    public void updateStatus(String status) {
        this.status = status;
    }

    public void assignDefaultStatus() {
        if (this.status == null || this.status.trim().isEmpty()) {
            this.status = "Available";
        }
    }

    public List<String> validateDetails() {
        List<String> errors = new ArrayList<>();
        if (assetId == null || assetId.trim().isEmpty()) {
            errors.add("Asset ID is required.");
        }
        if (assetName == null || assetName.trim().isEmpty()) {
            errors.add("Asset Name is required.");
        }
        if (category == null || category.trim().isEmpty()) {
            errors.add("Category is required.");
        }
        if (status != null && !status.trim().isEmpty() && !VALID_STATUSES.contains(status)) {
            errors.add("Invalid status: " + status);
        }
        if (quantity != null && quantity <= 0) {
            errors.add("Quantity must be a positive integer.");
        }
        if (originalPrice != null && originalPrice.compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Original price cannot be negative.");
        }
        if (expiryDate != null) {
            if (!"Borrowed".equals(status)) {
                errors.add("Clear the Expiry Date unless the status is Borrowed.");
            }
            if (purchaseDate == null || !expiryDate.isAfter(purchaseDate)) {
                errors.add("Expiry Date requires a Purchase Date and must be later than it.");
            }
        }
        return errors;
    }
}