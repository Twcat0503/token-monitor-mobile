<p align="right"><a href="./README.md">EN</a> | <strong>繁中</strong></p>

# Token Monitor Mobile

[Token Monitor](https://github.com/Javis603/token-monitor) 的非官方 Android App。打開手機就能知道：AI 方案的額度還剩多少，什麼時候重置。

Token Monitor 會收集你電腦上各種 AI 程式開發工具的用量，集中到你自己架設的 hub。本 App 讀取這個 hub，把數字顯示在手機上。它只會讀取：不會更改 hub 上的任何東西，也不會在手機上收集用量。除了 hub，只有在你檢查 App 更新時才會連線到 GitHub。

> [!NOTE]
> 目前尚未發布任何版本。需要準備什麼、現在如何試用，請見[使用指南](docs/guide.zh-TW.md)。

## 功能

- **總覽**：最快用完的額度、依重置時間排列的其他額度，以及今天的 token 數與預估成本。要顯示哪些區塊、怎麼排序都可以自訂。
- **用量**：依工具、模型、專案與會話查看 token 用在哪裡，另有每日趨勢、12 個月的月曆與輸出速度。
- **額度**：各服務帳號的額度與重置時間、餘額與支出上限，以及記錄在 hub 上的訂閱。
- **裝置**：哪些電腦正在回報，哪些已經停止回報。
- **Live 模式**：在你設定的時間內，用一則通知即時追蹤一個額度，可以優先顯示剩餘量或目前的 token 速度。Android 16 以上還會顯示在狀態列與鎖定畫面，系統允許時也會進入手機品牌的膠囊。
- **小工具**：四種主畫面小工具，分別顯示單一額度、所有額度、今日用量與摘要。
- **如實呈現**：App 會標明資料是多久前的；hub 沒有提供的數值會顯示為未知，不會當成零。
- **更新**：可以向 GitHub 檢查新版本，點選後直接在 App 內下載並安裝。
- **適合各種使用方式**：支援英文與繁體中文、淺色與深色主題、14 種顯示幣別、手機與平板；沒有 hub 也能用範例資料試用。

## 致謝

- [Token Monitor](https://github.com/Javis603/token-monitor)（MIT）定義了 hub 與其通訊協定。幣別清單、內建匯率，以及模型名稱與 token 速度的計算規則改寫自該專案。
- [Geist](https://github.com/vercel/geist-font) 字型（SIL Open Font License 1.1）與 [Material Symbols](https://github.com/google/material-design-icons) 圖示（Apache License 2.0）。
- [其他社群客戶端](docs/research/prior-art.md)提供了參考。本 App 從頭撰寫。

## 開源

本專案以 [MIT 授權](LICENSE)釋出，與 Token Monitor 官方專案沒有任何關係，也未獲其背書。

歡迎貢獻程式碼或回報裝置測試結果，請從 [CONTRIBUTING.md](CONTRIBUTING.md) 開始。安裝設定、設計決策等其他內容，都列在[文件索引](docs/README.md)。
