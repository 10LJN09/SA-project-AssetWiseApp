import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AssetManager {
    private final List<Asset> assets;
    private final AssetDataFile assetDataFile;
    private String lastErrorMessage = "";

    public AssetManager(AssetDataFile assetDataFile) {
        this.assetDataFile = assetDataFile;
        this.assets = new ArrayList<>();
        try {
            this.assets.addAll(assetDataFile.loadAssets());
        } catch (IOException e) {
            this.lastErrorMessage = "Failed to load CSV: " + e.getMessage();
        }
    }

    public List<Asset> getAssets() {
        return Collections.unmodifiableList(assets);
    }

    public String getLastErrorMessage() {
        return lastErrorMessage;
    }

    public boolean isAssetIdUnique(String assetId) {
        if (assetId == null) return false;
        for (Asset a : assets) {
            if (a.getAssetId().equalsIgnoreCase(assetId.trim())) {
                return false;
            }
        }
        return true;
    }

    // 對應 UCD S-1: Add Asset
    public boolean addAsset(Asset asset) {
        lastErrorMessage = "";
        if (asset == null) {
            lastErrorMessage = "Asset cannot be null.";
            return false;
        }
        asset.assignDefaultStatus();

        List<String> errors = asset.validateDetails();
        if (!errors.isEmpty()) {
            lastErrorMessage = String.join("\n", errors);
            return false;
        }
        if (!isAssetIdUnique(asset.getAssetId())) {
            lastErrorMessage = "Asset ID already exists.";
            return false;
        }

        List<Asset> candidateAssets = new ArrayList<>(assets);
        candidateAssets.add(asset);
        return saveChanges(candidateAssets);
    }

    // 對應 UCD S-2: Edit Asset & Sequence Diagram
    public boolean editAsset(String assetId, Asset details) {
        lastErrorMessage = "";
        if (assetId == null || details == null) {
            lastErrorMessage = "Invalid asset data.";
            return false;
        }

        List<String> errors = details.validateDetails();
        if (!errors.isEmpty()) {
            lastErrorMessage = String.join("\n", errors);
            return false;
        }

        int targetIndex = -1;
        for (int i = 0; i < assets.size(); i++) {
            if (assets.get(i).getAssetId().equals(assetId)) {
                targetIndex = i;
                break;
            }
        }
        if (targetIndex == -1) {
            lastErrorMessage = "Asset not found: " + assetId;
            return false;
        }

        // Copy-before-commit：先在候選清單更新，確保 CSV 失敗時原資料不受影響
        List<Asset> candidateAssets = new ArrayList<>();
        for (int i = 0; i < assets.size(); i++) {
            Asset copy = assets.get(i).getAssetDetails();
            if (i == targetIndex) {
                copy.updateDetails(details);
            }
            candidateAssets.add(copy);
        }

        return saveChanges(candidateAssets);
    }

    // 對應 UCD S-3: Delete Asset
    public boolean deleteAsset(Asset asset) {
        lastErrorMessage = "";
        if (asset == null) {
            lastErrorMessage = "No asset selected.";
            return false;
        }
        List<Asset> candidateAssets = new ArrayList<>();
        boolean removed = false;
        for (Asset a : assets) {
            if (a.getAssetId().equals(asset.getAssetId())) {
                removed = true;
            } else {
                candidateAssets.add(a);
            }
        }
        if (!removed) {
            lastErrorMessage = "Asset not found.";
            return false;
        }
        return saveChanges(candidateAssets);
    }

    // 對應 CD: + saveChanges(candidateAssets : List<Asset>) : boolean
    public boolean saveChanges(List<Asset> candidateAssets) {
        boolean saved = assetDataFile.saveAssets(candidateAssets);
        if (!saved) {
            lastErrorMessage = "Save failed. Please try again later.";
            return false;
        }
        assets.clear();
        assets.addAll(candidateAssets);
        return true;
    }
}