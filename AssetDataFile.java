import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.DosFileAttributeView;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AssetDataFile {
    private final Path filePath;

    public AssetDataFile(Path filePath) {
        this.filePath = filePath;
    }

    public Path getFilePath() {
        return filePath;
    }

    public List<Asset> loadAssets() throws IOException {
        List<Asset> loaded = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return loaded;
        }
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] cols = parseCsvLine(line);
                if (cols.length < 4) continue;

                String id = cols[0].trim();
                String name = cols[1].trim();
                String category = cols[2].trim();
                String status = cols[3].trim();
                Integer qty = (cols.length > 4 && !cols[4].trim().isEmpty())
                        ? Integer.parseInt(cols[4].trim()) : null;
                String assignee = (cols.length > 5) ? cols[5].trim() : "";
                String location = (cols.length > 6) ? cols[6].trim() : "";
                BigDecimal price = (cols.length > 7 && !cols[7].trim().isEmpty())
                        ? new BigDecimal(cols[7].trim()) : null;
                LocalDate purchaseDate = (cols.length > 8 && !cols[8].trim().isEmpty())
                        ? LocalDate.parse(cols[8].trim()) : null;

                // Older CSV files have only nine columns.
                LocalDate expiryDate = (cols.length > 9 && !cols[9].trim().isEmpty())
                        ? LocalDate.parse(cols[9].trim()) : null;

                loaded.add(new Asset(id, name, category, status, qty, assignee, location, price, purchaseDate, expiryDate));
            }
        }
        return loaded;
    }

    /**
     * 寫入 CSV 並在失敗時保留既有檔案內容（對應 UCD 5a1: Save Failed）
     */
    public boolean saveAssets(List<Asset> assets) {
        Path tempFile = filePath.resolveSibling(filePath.getFileName().toString() + ".tmp");
        try {
            // Check the Windows read-only flag directly. The write and move also enforce permissions.
            DosFileAttributeView dos = java.io.File.separatorChar == '\\'
                    ? Files.getFileAttributeView(filePath, DosFileAttributeView.class) : null;
            if (Files.exists(filePath) && (dos == null ? !Files.isWritable(filePath) : dos.readAttributes().isReadOnly())) {
                return false;
            }
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                writer.write("assetId,assetName,category,status,quantity,assignee,location,originalPrice,purchaseDate,expiryDate");
                writer.newLine();
                for (Asset a : assets) {
                    writer.write(String.join(",",
                            escapeCsv(a.getAssetId()),
                            escapeCsv(a.getAssetName()),
                            escapeCsv(a.getCategory()),
                            escapeCsv(a.getStatus()),
                            a.getQuantity() == null ? "" : a.getQuantity().toString(),
                            escapeCsv(a.getAssignee()),
                            escapeCsv(a.getLocation()),
                            a.getOriginalPrice() == null ? "" : a.getOriginalPrice().toPlainString(),
                            a.getPurchaseDate() == null ? "" : a.getPurchaseDate().toString(),
                            a.getExpiryDate() == null ? "" : a.getExpiryDate().toString()
                    ));
                    writer.newLine();
                }
            }
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
            }
            return false;
        }
    }

    private String escapeCsv(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }

    private String[] parseCsvLine(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                tokens.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        tokens.add(sb.toString());
        return tokens.toArray(new String[0]);
    }
}