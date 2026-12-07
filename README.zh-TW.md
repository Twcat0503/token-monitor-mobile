<p align="right"><a href="./README.md">EN</a> | <strong>繁中</strong></p>

# Token Monitor Mobile

非官方、唯讀的 Android 應用程式，用來讀取 [Token Monitor](https://github.com/Javis603/token-monitor) hub 的資料。在手機上查看各 AI 程式開發工具的 token 用量、預估費用與方案額度，並透過狀態列、鎖定畫面與主畫面隨時掌握數字。

> [!IMPORTANT]
> **開發初期，尚未發布任何版本。** 進度請見[開發路線圖](docs/ROADMAP.md)。
> 本專案與 Token Monitor 官方專案沒有任何關係，也未獲其背書。

## 運作方式

```text
桌面小工具 / 無頭 agent ── POST /api/ingest ──▶ Token Monitor hub ◀── GET /api/stats、SSE 串流 ── 本 App
```

你的電腦照常把用量回報到你自己的 hub。本 App 用同一組共享密鑰從 hub 讀取資料，不會寫入 hub，也不會在手機上收集用量。

## 規劃中的功能

- **總覽**：今日、本月與累計的 token 數及預估費用。
- **用量**：token 用在哪裡：token 組成、工具與模型、專案、今日與本月的會話，以及每日趨勢、12 個月的月曆與輸出速度。
- **額度**：各服務帳號的用量時間窗（例如 5 小時、每週）與重置時間、以原幣顯示的餘額與支出上限，以及 hub 上記錄的訂閱、下次扣款日與每月花費。
- **裝置**：哪些電腦正在回報、哪些已經過期未更新。
- **Live 模式**：透過 hub 的 SSE 串流即時更新，在你設定的時間內以常駐通知顯示。
- **常駐顯示**：Android 16 Live Updates、系統開放給第三方 App 的品牌膠囊、主畫面小工具與快速設定圖塊；每一種都能退回標準通知。

## 需求

- Android 8.0（API 26）以上。部分顯示方式需要較新的 Android 或特定品牌系統，見下方支援表。
- 手機連得到的 Token Monitor hub（自架 Node hub 或 Cloudflare Worker）與其共享密鑰。架設方式請參考[上游文件](https://github.com/Javis603/token-monitor#readme)。
- 強烈建議使用 HTTPS；純 HTTP 只接受區域網路或 VPN 內的位址。

## 常駐顯示支援

目前文件研究的結果如下（尚未經實機驗證）：

- **Android 16 以上**：Live Updates，會出現在狀態列小膠囊，並釘選在鎖定畫面與通知欄。Android 17 另外新增精簡的數據版面。
- **OPPO / OnePlus（ColorOS / OxygenOS 16 以上）**：在系統設定為本 App 打開對應開關後，Live Updates 會出現在流體雲 / Live Alerts；App 會一步步引導你設定。
- **Samsung（One UI 8 / 9）**：據報導 Live Updates 會進入 Now Bar。
- **小米、vivo、榮耀、華為**：品牌私有的膠囊 API 需要廠商核准，本 App 不支援；你仍會看到標準通知，系統有顯示的話也會看到 Live Update 小膠囊。
- **所有手機**：主畫面小工具與快速設定圖塊。

依照 Android 的設計準則，只有在你開啟 Live 模式期間才會使用 Live Updates。完整調查見 [docs/research/persistent-display.md](docs/research/persistent-display.md)；各顯示方式在實機驗證後，這份清單會換成依裝置整理的支援表。歡迎用 **Persistent display report** 問題表單回報你的裝置測試結果。

## 隱私

hub 密鑰以加密方式存在裝置上；App 只會連線到你的 hub，沒有分析追蹤也沒有廣告。詳見 [docs/privacy.md](docs/privacy.md)。

## 參與貢獻

請先閱讀 [CONTRIBUTING.md](CONTRIBUTING.md) 與 [AGENTS.md](AGENTS.md)（專案規則，人類與程式代理一體適用）。參與者皆須遵守[行為準則](CODE_OF_CONDUCT.md)。安全性問題請依 [SECURITY.md](SECURITY.md) 私下回報。

## 致謝

- [Token Monitor](https://github.com/Javis603/token-monitor)（MIT）定義了 hub 與其 HTTP 協定。顯示幣別清單與內建匯率改寫自其 `src/shared/currency.js`。
- [Geist](https://github.com/vercel/geist-font) 字型（SIL Open Font License 1.1）與 [Material Symbols](https://github.com/google/material-design-icons) 圖示（Apache License 2.0）。
- 其他社群客戶端列於 [docs/research/prior-art.md](docs/research/prior-art.md)。本 App 從頭撰寫；若改寫自 MIT 授權專案的程式碼，會在檔案內與變更紀錄中註明出處。

## 授權

[MIT](LICENSE)
