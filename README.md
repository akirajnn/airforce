# G1000 飛控儀表板

用手機的 GPS 與方向感應器，做出一套航空風格的飛行儀表板 —— 平常開車的時候打開，螢幕上就是姿態儀、速度帶、高度帶、飛行計畫，感覺像是自己坐在駕駛艙裡飛向某個地方。

單一 `index.html` 檔案，不需要安裝、不需要建置工具，用瀏覽器打開就能跑。

## 為什麼做這個

我一直很喜歡飛行，但現實中有太多門檻讓我無法真正成為飛行員——高昂的訓練費用、嚴格的法規與體檢，還有時間與機會的限制，都讓「開飛機」這件事離我很遠。

於是我做了這個儀表板。每次開車的時候，看著螢幕上的姿態儀、速度表、飛行計畫，就好像自己真的坐在駕駛艙裡，朝著某個目的地飛去。這是我用自己的方式，完成這個夢想。

（app 內按左上角 **ℹ ABOUT** 也看得到這段話，會跟著系統語言自動切換中/英文。）

## 功能

- **PFD**：A321neo 風格姿態儀（直長圓角球體）、速度帶、高度帶、VSI、航向帶、FMA，資料來源是手機 GPS 與方向感應器（`deviceorientation`），沒有感應器或訊號時會自動切換模擬模式。
- **EWD**：精簡版引擎/警告顯示，用 GPS 車速估算 2000cc 汽油車的概略油耗（U 型油耗曲線），純參考用，不是真實車輛數據。
- **MCDU**：仿 A320 CDU 觸控複刻，暫存列 + LSK 線選鍵操作邏輯，可以輸入飛行計畫航點與 PERF INIT 資料，存在 `localStorage`。
- **NAV**：Leaflet 地圖顯示目前位置、軌跡、飛行計畫航線。
- **WX RADAR**：串接 [RainViewer](https://www.rainviewer.com/) 的降水雷達與紅外線衛星雲圖。
- **夜間紅光模式**：左上角 🌙 NIGHT 按鈕，一鍵把 PFD／EWD／NAV／WX RADAR／MCDU 全部轉成暗紅色調。
- **中英文切換**：自動偵測系統語言（`navigator.language`），中文系統顯示中文，其餘一律英文。

## 怎麼跑

直接用瀏覽器開啟 `index.html` 即可。

- GPS／方向感應器需要 **HTTPS**（或 `localhost`）才能使用，用 `file://` 開啟或非 HTTPS 網域會跳出警告，且瀏覽器可能拒絕授權。
- iOS 需要額外跳出授權彈窗才能存取陀螺儀方向資料。
- 沒有 GPS 訊號時，5 秒後會自動切換成模擬飛行模式（畫面右上角會顯示 `SIM MODE`）。

若要部署到手機上長期使用（例如放在車上當儀表板），建議架在有 HTTPS 的靜態網站服務上（GitHub Pages、Netlify、Vercel 都可以直接丟這個檔案）。

## 技術

- 純 HTML / CSS / JavaScript，沒有任何建置流程或框架
- [Leaflet.js](https://leafletjs.com/)：地圖圖層
- [RainViewer API](https://www.rainviewer.com/api.html)：降水雷達與衛星雲圖圖磚
- Web API：`Geolocation`、`DeviceOrientationEvent`
- `localStorage`：保存飛行計畫、PERF 設定、夜間模式偏好

## 注意事項

- 油耗、風向等數據皆為**概略模擬估算**，不是實際車輛或氣象數據。
- MCDU／PERF 頁面的效能估算數字僅供模擬顯示用途。

---

## English

A phone-sensor-powered, aviation-style flight instrument dashboard — open it while driving and the screen shows an attitude indicator, speed/altitude tapes, and a flight plan, like sitting in a cockpit heading somewhere.

Single `index.html` file, no build step, no install — just open it in a browser.

**Why**: I've always loved flying, but too many things in real life stood between me and actually becoming a pilot — training costs, regulations, medical requirements, time and opportunity. So I built this dashboard instead. Every drive becomes a flight.

**Features**: A321neo-style PFD, a simplified EWD (GPS speed + estimated fuel economy for a 2.0L car), a touchable A320-CDU-style MCDU (scratchpad + LSK input), a Leaflet-based NAV map, RainViewer-powered WX radar, a one-tap night/red-light mode, and automatic zh/en switching based on system language.

Just open `index.html`. GPS/orientation sensors require HTTPS (or `localhost`); without a GPS fix it falls back to a simulated flight after 5 seconds.
