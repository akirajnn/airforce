# G1000 飛控儀表板

用手機的 GPS 與方向感應器，做出一套航空風格的飛行儀表板 —— 平常開車的時候打開，螢幕上就是姿態儀、速度帶、高度帶、飛行計畫，感覺像是自己坐在駕駛艙裡飛向某個地方。

Repo 裡有兩個完全獨立、單一檔案的版本，不需要安裝、不需要建置工具，用瀏覽器打開就能跑：

- **`index.html`** — 民航機風格（G1000/A320neo）
- **`fighter.html`** — 戰機風格（HUD/UFC），兩邊互不影響，狀態列都有按鈕可以互跳

## 為什麼做這個

我一直很喜歡飛行，但現實中有太多門檻讓我無法真正成為飛行員——高昂的訓練費用、嚴格的法規與體檢，還有時間與機會的限制，都讓「開飛機」這件事離我很遠。

於是我做了這個儀表板。每次開車的時候，看著螢幕上的姿態儀、速度表、飛行計畫，就好像自己真的坐在駕駛艙裡，朝著某個目的地飛去。這是我用自己的方式，完成這個夢想。

（app 內按左上角 **ℹ ABOUT** 也看得到這段話。）

## 進入畫面

打開 `index.html` 會先看到密碼鎖定畫面（四個綠色框框 + 綠色數字鍵盤），輸入 **6611** 才能進入。答對後會寫入 cookie，**6 小時內**免再輸入；右上角有 **⏻ LOGOUT** 按鈕可以隨時登出、清掉這個 cookie。

## `index.html` 功能（民航版）

- **PFD**：波音風格，佔滿整個左側面板。黑底上是藍天棕地的姿態儀、灰色速度帶與高度帶、右側垂直速度表、頂列 FMA，底部是隨航向旋轉的航向弧。帶子上方的洋紅色數字與游標是 MCDU PERF INIT 設定的巡航速度與高度；有飛行計畫時，航向弧上的洋紅色游標和姿態儀下方的綠色讀數會指出下一個航點的方位與距離。速度帶單位是節，下方另外顯示 km/h。資料來源是手機 GPS 與方向感應器（`deviceorientation`）。沒有方向感應器時，坡度改用 GPS 航向變化模擬（轉彎越久越傾斜，停止轉向自動回正，且用低通濾波過濾單次 GPS 飄移，避免亂跳）；完全沒有 GPS 訊號時才會切換成整套模擬飛行模式。時速超過 65／100 km/h 會各響一聲合成鐘聲提醒，左上角 **🔊 SOUND** 按鈕可以隨時關閉（塞車時用）。
- **MCDU**：仿 A320 CDU 觸控複刻，暫存列 + LSK 線選鍵操作邏輯，可以輸入飛行計畫航點與 PERF INIT 資料，存在 `localStorage`。
- **NAV**：Leaflet 地圖顯示目前位置、軌跡、飛行計畫航線。**離線時自動切換**成內建的純框線世界地圖（Natural Earth 海岸線資料），有網路連線恢復偵測，會自動切回真實地圖。
- **WX RADAR**：串接 [RainViewer](https://www.rainviewer.com/) 的降水雷達（Universal Blue 官方色階）與紅外線衛星雲圖（灰階原圖用 CSS 濾鏡染成青色，跟座艙色調一致）。新的雷達圖載入完成才淡入替換舊圖，換張時不會閃空白。RainViewer 的衛星雲圖偶爾會整批沒有資料，這時標題列會顯示 `NO SAT DATA`，等上游恢復就會自動出現。
- **TRAFFIC**：360° PPI 雷達樣式，顯示附近飛機（黃色回波，含旋轉掃描動畫），資料來源 [adsb.lol](https://adsb.lol/) 免費 ADS-B 聚合 API，僅供參考，涵蓋率視 ADS-B 回報範圍而定。**預設是關的**，標題列顯示 `OFFLINE` —— 因為這頁需要自己準備一支代理，設定方式見下方〈TRAFFIC 資料代理設定〉。設定好之後如果上游掛掉，標題列會改顯示 `SRC OFFLINE`。
- **夜間紅光模式**：左上角 🌙 NIGHT 按鈕，一鍵把 PFD／NAV／WX RADAR／TRAFFIC／MCDU 全部轉成暗紅色調。
- **介面語言**：兩個版本的介面都固定英文，不跟系統語言切換。

## `fighter.html` 功能（戰機版）

固定英文介面，跟民航版共用同一套 GPS/感應器邏輯，但畫面全部改成戰機風格：

- **HUD**：黑底綠色單色向量符號（俯仰刻度、速度向量、G 錶、AOA），可以開啟**手機鏡頭透視模式**（📷 按鈕），把即時鏡頭畫面當「透明玻璃」，HUD 符號疊在真實畫面上。
- **引擎資訊條**：RPM% / FTIT / 油量，跟著模擬飛行階段（平飛/轉彎/爬升）連動。
- **UFC**：仿真實 Up-Front Control 面板，暫存列 + OS1-OS4 選擇鍵輸入航點（STEERPT），可以用 MARK 直接用目前 GPS 位置寫入，也能手動打經緯度。
- **STORES**：火控/掛載頁，5 個掛載點可點選循環切換掛載類型，MASTER ARM 保險/解保開關。
- **TSD**：綠色單色戰術地圖，航點用菱形標記。
- **RDR**：搜索雷達風格，同樣接 RainViewer 真實降雨雷達資料，PPI 掃描畫面。
- **TERR**：3D 地形線框。以目前 GPS 位置為中心抓約 3.5 km 見方的高程資料（時速超過 100 km/h 自動放大成約 7 km，降到 85 km/h 以下再縮回），即時算出等高線，用透視投影畫成青色線框，視角從自己後上方往前看、隨航向旋轉；UFC 設定的航點會以立柱標在地形上。自己的位置是一架線框 F/A-18，會跟著坡度傾斜，引擎尾焰長度隨車速變化（0 km/h 幾乎沒有，120 km/h 以上全長）。移動超過 800 m（放大時 1.6 km）才重抓資料，兩筆 GPS 定位之間會依速度與航向推算位置讓畫面連續移動，平地會自動放大垂直比例。需要網路。左側頁簽列 HUD／UFC 旁邊另有一顆 **TERR** 開關，可以把同一份地形疊在 HUD 符號底下（調暗顯示，可跟鏡頭透視模式同時開），開關狀態會記住。

## 怎麼跑

直接用瀏覽器開啟 `index.html`（或 `fighter.html`）即可，密碼是 `6611`。

- GPS／方向感應器（／相機，戰機版限定）需要 **HTTPS**（或 `localhost`）才能使用，用 `file://` 開啟或非 HTTPS 網域會跳出警告，且瀏覽器可能拒絕授權。
- iOS 需要額外跳出授權彈窗才能存取陀螺儀方向資料。
- 沒有 GPS 訊號時，5 秒後會自動切換成模擬飛行模式（畫面右上角會顯示 `SIM MODE`）。
- 密碼鎖定用的 cookie 在純 `file://` 開啟時，部分瀏覽器可能不會儲存；部署到有 HTTPS 網址的地方才能穩定運作。

若要部署到手機上長期使用（例如放在車上當儀表板），建議架在有 HTTPS 的靜態網站服務上（GitHub Pages、Netlify、Vercel 都可以，把整個 repo 丟上去就好：兩個 HTML 之外還需要 `vendor/`、`icons/`、兩個 manifest 和 `sw.js`）。部署好之後，手機瀏覽器選單裡的「加到主畫面 / 安裝應用程式」可以把它變成一個獨立圖示的類 app 體驗，不需要另外包 APK。

### 安裝到車機（副廠 Android 主機）

兩個檔案都已經是可安裝的 PWA（各自有獨立的 `manifest.json` / `manifest-fighter.json` 和圖示、`sw.js`）。如果車機內建瀏覽器選單沒有「加到主畫面」這個功能（很多副廠 Android 車機的精簡瀏覽器都沒有），可以改用 [PWA Builder](https://www.pwabuilder.com) 包成 Android APK 直接安裝：

1. 網站部署好 HTTPS 網址後，到 pwabuilder.com 分別貼 `index.html`／`fighter.html` 的網址（兩個 manifest 各自獨立，需要各跑一次）
2. 選 **Android** 平台，產生 TWA（Trusted Web Activity）安裝包並下載簽名 APK
3. 若要全螢幕、不顯示網址列，需在網站根目錄放 `/.well-known/assetlinks.json` 做網域驗證
4. 把 APK 用隨身碟拷進車機、由內建檔案管理員安裝（需開啟「安裝未知來源」），或用 `adb install` 安裝

#### 車機沒有 Chrome：改用內建的 WebView 殼

PWA Builder 產生的 TWA 需要車機上有 Chrome。沒有的話可以用 `android/` 資料夾裡的 WebView 殼：一個只有單一 Activity 的小 App，全螢幕橫向載入 GitHub Pages 上的儀表板，並把網頁的定位與相機權限請求轉給 Android。最低支援 Android 7，不依賴 Chrome。

建置不需要 Android Studio 或 Gradle，只要 JDK 17 和 Android SDK（`platforms;android-34`、`build-tools;34.0.0`），在 Git Bash 執行：

```
ANDROID_TOOLS=/w/android-tools android/build.sh
```

產出在 `android/build/airforce.apk`。簽名金鑰放在 `$ANDROID_TOOLS/keys/`、不在 repo 裡，第一次建置會自動產生一把測試金鑰；之後的版本要用同一把簽，否則得先解除安裝舊版。殼載入的是線上網址，所以儀表板更新後不用重包 APK。

定位不走 WebView 的 `navigator.geolocation`：殼自己用 `LocationManager` 讀系統 GPS，每筆定位直接推給網頁（`window.__nativeFix`），回到前景時會重新註冊，超過 30 秒沒有新定位也會自動重新註冊。這是因為部分車機的 WebView 定位在 App 暫停或車機休眠後就不再回報。狀態列的 GPS 徽章會標示定位來源：`GPS[N]` 是殼的原生定位，`GPS[W]` 是瀏覽器定位；超過 5 秒沒有新定位顯示 `LOST`；`NO SIGNAL` 後面的代碼是原因（`E1` 權限被拒、`E2` 定位不可用、`E3` 逾時、`OFF` 系統定位關閉、`PERM` App 沒有定位權限、`NOGPS` 車機沒有 GPS 來源）。改到 `android/` 底下的檔案才需要重包並重裝 APK。

APK 另外帶一個獨立的桌面圖示 **AIRFORCE GPS TEST**：純原生的 GPS 檢查畫面，不經過 WebView 也不需要網路。按 START GPS 手動要定位，畫面會顯示權限、系統 GPS 開關、可見／使用中的衛星數、首次定位花的時間和每筆定位內容；LAST KNOWN 列出各來源最後一次的位置，NETWORK 測試網路定位，SETTINGS 開啟系統定位設定。儀表板沒有位置時，用它分辨是車機本身沒定位，還是定位沒送到網頁。

注意：車機通常沒有加速度計／磁力計，`deviceorientation` 抓不到資料時，姿態儀改用 GPS 航向變化模擬坡度（持續同方向轉彎會逐漸傾斜，停止轉向後自動回正），俯仰則維持水平；GPS 定位本身只要車機有內建 GPS 晶片並接到 Android 定位服務，通常可以正常運作。

## TRAFFIC 資料代理設定

TRAFFIC 出廠是關著的，標題列顯示 `OFFLINE`。要讓它動起來得自己準備一支代理，然後在 **TRAFFIC 頁面右側的 `SRC` 按鈕**裡把代理網址貼進去。

網址存在瀏覽器的 `localStorage`（key 是 `g1000_tfc_proxy`），**不寫在原始碼裡** —— 這個 repo 是公開的，而且每個人得用自己那一份。所以是每台裝置各自設定一次，清掉瀏覽器資料就要重設。

### 為什麼需要代理

原本用的 airplanes.live 免費匿名 API 已經改成要申請 auth key（現在直接打會回 `403: Check auth key`），所以改接 adsb.lol。但 adsb.lol 不送 `Access-Control-Allow-Origin`，瀏覽器不准網頁直接呼叫它 —— adsb.fi 和 OpenSky 也一樣。中間必須有一支伺服器端的東西代打。

### ⚠️ Cloudflare Workers 目前行不通

`worker/adsb-proxy.js` 原本是寫給 Cloudflare Workers 的，但實測**從 Workers 出去的請求會被 adsb.lol 擋掉**：

| 路徑 | 結果 |
|---|---|
| 家用網路直連 adsb.lol | 200，35 架 |
| 透過 Cloudflare Worker | **429 Too Many Requests**（nginx） |
| 透過 Cloudflare Worker 打 adsb.fi | **403** Cloudflare 阻擋頁 |

Workers 對外是走 Cloudflare 的共用 egress IP 池，跟全世界其他 Workers 使用者共用；adsb.lol 自己也在 Cloudflare 後面，那批 IP 在他們的 nginx 眼裡流量大到長期處於限流狀態。這不是自己的用量造成的，第一個請求就會 429。**Cloudflare Pages Functions 也一樣沒救**，它跑在同一個 runtime、同一批出口 IP。

所以要真的跑起來，代理得放在出口 IP 不是 Cloudflare 的地方（Deno Deploy、Vercel 的 Node serverless、Netlify Functions、Fly.io 之類），或是之後向 adsb.lol 申請 API key。`worker/adsb-proxy.js` 的邏輯本身是通的（參數驗證、250NM 上限、座標取到小數兩位、邊緣快取 10 秒），搬到別的 runtime 只要換 handler 簽名。

### 代理該做的事

不管放在哪，有兩件事別漏：

- **User-Agent 一定要帶識別資訊**。adsb.lol 會用 `403 User-Agent too generic; include valid contact info.` 擋掉泛用 UA，`worker/adsb-proxy.js` 裡的 `USER_AGENT` 常數是必要的、不是裝飾。
- **收斂請求**。原本的實作會把座標四捨五入到小數兩位當快取 key、邊緣快取 10 秒，避免多開分頁一直打上游。

前端這邊則是**只有 TRAFFIC 分頁開著、而且頁面在前景時才會每 20 秒抓一次** —— 切到別的分頁或螢幕關掉就停。

adsb.lol 的資料是 ODbL 1.0 授權，公開使用需要標示來源，畫面左下角的 `DATA: ADSB.LOL` 就是。他們文件也提到未來可能會加上 rate limiting 跟 API key 要求（key 要靠餵資料給他們取得），真的那天到了，key 放進代理的環境變數就好，不會裸露在這份公開原始碼裡。

## 技術

- 純 HTML / CSS / JavaScript，沒有任何建置流程或框架，`index.html`／`fighter.html` 互相獨立，沒有共用程式碼
- [Leaflet.js](https://leafletjs.com/) 1.9.4：地圖圖層。放在 repo 的 `vendor/` 裡而不是走 CDN，這樣 `sw.js` 才快取得到，沒網路時冷啟動也不會因為少了 Leaflet 而整頁停擺
- [RainViewer API](https://www.rainviewer.com/api.html)：降水雷達與衛星雲圖圖磚（圖磚網址的 `512`／`256` 是圖檔解析度，Leaflet 的 `tileSize` 必須固定 256 才對得上它的 x/y/z 網格；雷達原生資料只到 zoom 7，再放大是拉伸）
- [adsb.lol API](https://api.adsb.lol/docs)：附近飛機 ADS-B 即時位置（TRAFFIC 頁面。不開放 CORS，要經過自備的代理才叫得動，預設沒有設定所以整頁是 `OFFLINE`；`worker/adsb-proxy.js` 是參考實作，但別放在 Cloudflare Workers，理由見上）
- [Natural Earth](https://www.naturalearthdata.com/) 110m 海岸線資料：離線地圖框線（`index.html` 內嵌，簡化到 0.1 度精度）
- Web API：`Geolocation`、`DeviceOrientationEvent`、`MediaDevices.getUserMedia`（戰機版鏡頭 HUD）
- `localStorage` / `document.cookie`：保存飛行計畫、PERF 設定、夜間模式偏好、TRAFFIC 代理網址、密碼鎖定狀態

## 注意事項

- 引擎、風向等數據皆為**概略模擬估算**，不是實際車輛、飛機或氣象數據。
- MCDU／PERF、STORES／MASTER ARM 頁面純視覺展示，沒有真實效能計算或武器邏輯。
- 密碼鎖定是簡單的前端門檻（防隨手誤觸/借看用），不是真正的安全機制，程式碼跟密碼都在前端看得到。

## 致謝與資料來源

這個專案能跑起來，全部靠底下這些免費、公開的地圖／資料／工具，在此由衷感謝：

- **[Leaflet.js](https://leafletjs.com/)** — 全部地圖圖層（NAV／WX RADAR／TRAFFIC／TSD／RDR）都是用這套輕量地圖庫畫出來的。
- **[OpenStreetMap](https://www.openstreetmap.org/copyright)** — NAV 頁面的底圖圖磚。© OpenStreetMap contributors。
- **[Esri](https://www.esri.com/)** — WX RADAR／TRAFFIC／TSD／RDR 用的暗灰底圖（Canvas `World_Dark_Gray_Base`）與地名標籤層（`World_Dark_Gray_Reference`）圖磚，免 API key。原本用的 CARTO 底圖後來改成要 API key，沒帶 key 只會拿到浮水印圖磚，所以換掉。Tiles © Esri — Esri, HERE, Garmin, © OpenStreetMap contributors, and the GIS user community。
- **[RainViewer](https://www.rainviewer.com/)** — WX RADAR、`fighter.html` RDR 頁面用的即時降雨雷達與紅外線衛星雲圖資料。
- **[adsb.lol](https://adsb.lol/)** — TRAFFIC 頁面附近飛機的即時 ADS-B 回報資料，由社群志願者的接收站台餵入、免費公開查詢，也歡迎大家去加入他們的接收站網路。
- **[AWS Terrain Tiles](https://registry.opendata.aws/terrain-tiles/)**（原 Mapzen）— `fighter.html` TERR 頁面的高程資料（terrarium 編碼 PNG，免 API key），底層資料來自 SRTM、ETOPO1 等公開高程資料集。
- **[Natural Earth](https://www.naturalearthdata.com/)** — 離線地圖用的 110m 世界海岸線資料，簡化後內嵌在 `index.html` 裡。
- **[Google Fonts — Share Tech Mono](https://fonts.google.com/specimen/Share+Tech+Mono)** — 介面上看到的等寬字型。
- **[PWA Builder](https://www.pwabuilder.com)** — 把這兩個網頁包裝成可安裝 Android APK 用的工具。

以上資料與服務都是各自專案的免費／公開資源，本專案僅作個人非商業用途使用，實際資料授權與使用條款請以各專案官方頁面為準。

---

## English

A phone-sensor-powered, aviation-style flight instrument dashboard — open it while driving and the screen shows an attitude indicator, speed/altitude tapes, and a flight plan, like sitting in a cockpit heading somewhere.

Two fully independent, single-file apps in this repo, no build step, no install:

- **`index.html`** — civilian G1000/A320neo style
- **`fighter.html`** — military HUD/UFC style, English-only, cross-linked from the civilian dashboard's status bar

**Why**: I've always loved flying, but too many things in real life stood between me and actually becoming a pilot — training costs, regulations, medical requirements, time and opportunity. So I built this dashboard instead. Every drive becomes a flight.

**Entry**: `index.html` opens to a PIN lock screen (four green boxes, green keypad) — code is **6611**. A correct entry sets a cookie that skips the lock screen for **6 hours**; a **⏻ LOGOUT** button in the top-right clears it.

**Civilian features**: a Boeing-style PFD filling the left panel (attitude indicator, grey speed/altitude tapes, vertical-speed gauge, FMA row, and a heading arc whose magenta bug tracks the next flight-plan waypoint), a touchable A320-CDU-style MCDU (scratchpad + LSK input), a Leaflet-based NAV map that **falls back to a built-in wireframe world map when offline** (and auto-recovers), a RainViewer-powered WX radar (Universal Blue precipitation scheme plus a cyan-tinted IR satellite overlay, with cross-fading frame updates), a 360° PPI TRAFFIC page showing nearby aircraft via the [adsb.lol](https://adsb.lol/) ADS-B API (**off by default, shows `OFFLINE`** — it needs your own CORS proxy, whose URL you paste into the `SRC` button on that page; note that Cloudflare Workers egress is rate-limited by adsb.lol, see the setup section above), a synthesized chime that sounds once past 65 km/h and once past 100 km/h (toggleable via the **🔊 SOUND** button, handy in traffic), a one-tap night/red-light mode, and automatic zh/en switching based on system language.

**Fighter features**: a green-monochrome HUD with an optional **camera see-through overlay**, an engine strip driven by the simulated flight phase, a UFC for steerpoint entry (scratchpad + OS1-4 keys, GPS "MARK"), a STORES/fire-control page (loadout stations + MASTER ARM), a tactical map (TSD), a search-radar page (RDR) reusing the real RainViewer feed, and a real-time 3D terrain wireframe (TERR) that builds contour lines from elevation tiles around the current GPS position and rotates with heading.

Just open `index.html` or `fighter.html`. GPS/orientation/camera sensors require HTTPS (or `localhost`); without a GPS fix it falls back to a simulated flight after 5 seconds. For long-term phone use, host it somewhere with HTTPS (GitHub Pages, Netlify, Vercel) and use "Add to Home Screen" for an app-like experience — no APK packaging needed.

### Installing on a car head unit (aftermarket Android)

Both apps are already installable PWAs (separate `manifest.json` / `manifest-fighter.json`, icons, and `sw.js`). If your head unit's built-in browser has no "Add to Home Screen" option (common on stripped-down aftermarket Android units), use [PWA Builder](https://www.pwabuilder.com) to package each as an Android APK instead:

1. Once deployed over HTTPS, paste the `index.html`/`fighter.html` URL into pwabuilder.com (once per manifest)
2. Pick **Android**, generate a TWA (Trusted Web Activity) package, and download the signed APK
3. For a full-screen app look with no address bar, publish `/.well-known/assetlinks.json` for Digital Asset Links verification
4. Sideload the APK via USB drive + the file manager (enable "install unknown apps"), or `adb install`

Note: most head units lack accelerometer/magnetometer hardware, so `deviceorientation` won't get real data — the attitude indicator instead simulates bank angle from GPS heading changes (holding a turn banks it further, releasing the turn levels it back out automatically), while pitch stays level. GPS positioning should work normally as long as the unit has a GPS chip wired into Android's location service.
