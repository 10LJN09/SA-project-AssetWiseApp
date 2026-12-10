# AssetWiseJava 系統文件

以下為依照《系統分析設計期末專題說明》大綱格式撰寫的報告第 11 節與第 13 節正式文稿，直接複製貼入 Word 並套用「標楷體＋Times New Roman、12pt、行距 1.25、段落間距 1.5 行」即可（第 11 節請於 `[此處插入畫面截圖]` 位置補上實際操作截圖）：

---

## 11. 系統展示

本節針對核心使用案例「UC-01：管理社團資產（Manage Assets）」進行操作展示，展示步驟完全對應本報告第 5 節之 Activity Diagram 與第 6 節之 Use Case Description（UCD）流程，涵蓋一般流程（新增、修改／除役、刪除）與各項例外處理情境。

### 11.1 權限驗證與未登入阻擋（對應 UCD 2a1：Login Required）

1. **初始訪客模式（Club Member）**：啟動系統後，主畫面頂部狀態列顯示目前身分為 `Current Role: Club Member (Read-Only)`，一般社員無須登入即可瀏覽清冊、透過關鍵字或狀態下拉選單篩選資產，並點擊 `View Details & Valuation` 檢視詳情與折舊參考殘值。

2. **未登入阻擋管理操作**：訪客畫面會隱藏下方管理操作列。幹部可點擊右上角的 `Club Officer Log In` 登入。

> `[此處插入畫面截圖 11-1：訪客畫面顯示登入入口，並隱藏管理操作列]`

### 11.2 社團幹部登入（對應 Log In 與 AD `[signed in as Club Officer]`）

1. 點擊右上角 `Club Officer Log In` 按鈕開啟登入對話框，輸入幹部帳號（測試帳號：`ds0w0`，密碼：`113403520`）並確認送出。

2. 驗證通過後，頂部狀態列更新為 `Current Role: Club Officer (ds0w0)`，下方顯示新增、編輯／除役及刪除三個管理按鈕。

3. 點擊 `Log Out (Leave Management)` 後回到訪客模式，管理操作列會再次隱藏。

> `[此處插入畫面截圖 11-2：幹部登入對話框與登入成功後之管理介面]`

### 11.3 新增資產與資料驗證（對應 UCD S-1：Add Asset 及例外 S-1, 4a1–4a3）

1. **正常新增與預設狀態**：點擊 `+ Add Asset (S-1)` 開啟新增表單，輸入必填欄位：Asset ID 為 `MIC-2026-001`、Asset Name 為 `Shure SM58`、Category 為 `Audio`；Status 維持 `(Default: Available)` 不選取，並選填數量 `2`、保管人 `張學睿`、存放位置 `Club Room 302`、原價 `3500` 與購入日期。

2. **寫入 CSV 並更新清冊**：點擊確認送出後，系統自動呼叫 `assignDefaultStatus()` 將狀態設為 `Available`，通過 `validateDetails()` 與 `isAssetIdUnique()` 檢查後寫入 `assets.csv`，跳出成功提示並即時刷新主畫面清冊。

> `[此處插入畫面截圖 11-3：S-1 新增資產表單與成功寫入後之資產清冊]`

3. **例外驗證（編號重複與非法數值）**：

* 再次點擊 `+ Add Asset (S-1)` 並輸入已存在的 `MIC-2026-001`，系統阻斷新增並顯示 `Asset ID already exists.`（對應 UCD S-1, 4a2），確認後返回資產清冊且原資料不受影響。

* 若必填欄位留白、數量輸入負數（如 `-2`）或原價輸入負值（如 `-100`），系統顯示對應驗證錯誤訊息（對應 UCD S-1, 4a1 / 4a3），阻斷儲存並返回資產清冊。

> `[此處插入畫面截圖 11-4：重複 Asset ID 或數值驗證失敗之錯誤提示畫面]`

### 11.4 修改資產與標記除役（對應 UCD S-2：Edit Asset 與循序圖場景）

1. **選取目標資產並鎖定編號**：在資產清冊中選取編號 `PJ-001`（`Epson EB-X51 Projector`，目前狀態為 `Available`），點擊 `Edit / Retire Asset (S-2)`。系統建立該資產之資料複本（`getAssetDetails()`）並開啟編輯表單，其中 `Asset ID` 欄位呈現灰色唯讀鎖定狀態（`{readOnly}`），防止竄改既有資產編號。

2. **將已出售／報廢資產標記為 Retired**：模擬社團出售舊投影機之情境（對應第 9 節 Instance Sequence Diagram），將 Status 下拉選單由 `Available` 變更為 `Retired` 並送出。

3. **保留歷史紀錄**：系統驗證通過並呼叫 `editAsset("PJ-001", details)` 寫入 `assets.csv`，跳出更新成功訊息。返回清冊後可見 `PJ-001` 之狀態已更新為 `Retired` 且完整保留於清冊紀錄中，供後續幹部交接查核。

> `[此處插入畫面截圖 11-5：S-2 編輯表單（Asset ID 唯讀鎖定）與 PJ-001 狀態更新為 Retired 後之清冊]`

### 11.5 刪除誤建紀錄與取消刪除（對應 UCD S-3：Delete Asset 及例外 S-3, 3a1）

1. **取消刪除（UCD S-3, 3a1）**：選取測試用紀錄 `MIC-2026-001`，點擊 `Delete Erroneous Record (S-3)`。系統彈出確認視窗並顯示該筆資產編號與名稱（`MIC-2026-001` / `Shure SM58`）；點擊 `No` 取消操作後，視窗關閉並返回清冊，該筆紀錄完整保留。

2. **確認刪除誤建紀錄**：再次點擊 `Delete Erroneous Record (S-3)` 並於確認視窗點擊 `Yes`，系統呼叫 `deleteAsset()` 自清冊與 `assets.csv` 中移除該筆誤登紀錄，並顯示刪除成功訊息。

> `[此處插入畫面截圖 11-6：S-3 刪除確認對話框與確認刪除後更新之清冊]`

### 11.6 CSV 寫入失敗保護機制（對應 UCD 5a1：Save Failed）

1. **模擬寫入失敗**：於作業系統檔案總管中將 `assets.csv` 屬性勾選為「唯讀（Read-only）」，模擬磁碟權限異常或檔案遭鎖定之情況。

2. **保留原資料並返回清冊**：於系統內執行任意新增或修改操作並送出，系統因 `Files.isWritable(filePath)` 檢查未通過而終止覆寫，跳出 `Save failed. Please try again later.` 錯誤提示，跳過成功訊息並直接返回資產清冊，記憶體與硬碟中之既有資料均維持原狀未遭毀損（測試完畢後解除檔案唯讀屬性）。

> `[此處插入畫面截圖 11-7：模擬 CSV 唯讀時觸發 5a1 Save Failed 錯誤提示畫面]`

### 11.7 已知問題

#### 高優先

- **登入視窗預填有效的幹部帳密。** 開啟登入視窗時，帳號及密碼欄位已填入一組可用的非 `admin` 測試幹部帳密。使用者直接按確認即可取得資產管理權限。修正時應讓兩欄預設為空白，由幹部自行輸入帳密。
- **資產到期日可早於購入日。** 目前新增與編輯只檢查日期格式，未比較兩個日期。`assets.csv` 的 `lap-10` 購入日為 `2026-12-10`，到期日為 `2020-10-10`。兩欄都有值時，應在儲存前阻止到期日早於購入日的資料，並核對既有紀錄的正確日期後再更正。

#### 待確認欄位規則

- **`Available`（可借出）時可填到期日。** `lap-10` 同時標為 `Available` 並填有 `Expiry Date`。若此欄代表借用到期日，應只在 `Borrowed`（借出中）時填寫。若此欄代表資產本身的有效期限，`Available` 時也可填寫。
- **`Assignee`（保管人）可填純數字。** `lap-10` 的保管人填為 `35000`，與原價相同，可能是誤填。若欄位接受社員編號，應核對編號是否存在。若欄位只接受姓名，應提示使用者修正純數字輸入。

---

## 13. 安裝說明

### 13.1 系統環境需求

* **作業系統**：Windows 10 / 11、macOS 或 Linux（具備圖形化桌面環境）。

* **執行環境**：Java Development Kit（JDK）11 或以上版本（本專案僅使用 Java 標準函式庫 `java.awt`、`javax.swing`、`java.nio.file`、`java.math` 與 `java.time`，無須安裝任何第三方外部套件或資料庫伺服器）。

### 13.2 專案檔案結構

解壓縮本組繳交之程式壓縮檔後，確認 `AssetWiseJava` 資料夾內包含以下 6 個檔案（原始碼與 CSV 資料檔須置於同一工作目錄下）：

* `Asset.java`：領域實體類別，定義資產屬性、預設狀態指派與欄位規則驗證。

* `AssetManager.java`：控制類別，負責管理資產集合、編號唯一性檢查與變更提交协调。

* `AssetDataFile.java`：持久化類別，負責讀取 `assets.csv` 並透過暫存檔原子替換機制安全寫入變更。

* `AssetWiseApp.java`：圖形化使用者介面（Swing GUI）與程式進入點（`main` 方法）。

* `assets.csv`：社團資產清冊資料檔（UTF-8 編碼，含預設 10 筆測試資產）。

* `users.csv`：社團幹部登入帳號名冊（UTF-8 編碼）。

### 13.3 編譯與執行步驟

1. **確認 Java 環境**：開啟終端機（Windows CMD / PowerShell 或 macOS Terminal），輸入以下指令確認已正確安裝 JDK：

```bash
java -version
javac -version
```

2. **切換至專案目錄**：使用 `cd` 指令進入存放原始碼與 CSV 檔案之資料夾（請依實際解壓縮路徑調整）：

```bash
cd AssetWiseJava
```

3. **編譯 Java 原始碼**：執行以下指令以 UTF-8 編碼編譯所有 `.java` 檔案（編譯成功後目錄下會產生對應之 `.class` 檔）：

```bash
javac -encoding UTF-8 *.java
```

4. **啟動應用程式**：執行主程式類別 `AssetWiseApp` 開啟系統視窗：

```bash
java AssetWiseApp
```

### 13.4 測試帳號與操作注意事項

* **測試幹部帳號**：帳號 `ds0w0`／密碼 `113403520`（或帳號 `admin`／密碼 `admin123`）。

* **資料持久性驗證**：所有新增、修改（含標記 `Retired`）與刪除操作皆會即時寫入同目錄之 `assets.csv`；關閉視窗後重新執行 `java AssetWiseApp`，即可驗證變更已永久保存。

* **常見排錯**：若啟動時清冊顯示為空，請確認執行 `java AssetWiseApp` 時終端機所在之目前工作目錄（Working Directory）與 `assets.csv` 位於同一層資料夾。
#   S A - p r o j e c t - A s s e t W i s e A p p 
 
 