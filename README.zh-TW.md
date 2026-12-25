<p align="right"><a href="./README.md">EN</a> | <strong>繁中</strong></p>

# Token Monitor Mobile

[Token Monitor](https://github.com/Javis603/token-monitor) 的非官方 Android App。打開手機就能知道：AI 方案的額度還剩多少，什麼時候重置。

Token Monitor 會收集你電腦上各種 AI 程式開發工具的用量，集中到你自己架設的 hub。本 App 讀取這個 hub，把數字顯示在手機上。它只會讀取：不會更改 hub 上的任何東西，也不會在手機上收集用量。除了 hub，只有在你檢查 App 更新時才會連線到 GitHub。

> [!NOTE]
> 請從 [Releases 頁面](../../releases/latest)下載 App。需要準備什麼、如何安裝，請見[使用指南](docs/guide.zh-TW.md)。

<p align="center">
  <img src="docs/images/zh-TW/overview.png" width="30%" alt="總覽：一個額度剩餘 18%、重置時間，下方是其他額度">
  <img src="docs/images/zh-TW/trends.png" width="30%" alt="用量的趨勢頁：30 天的 token 與成本、每日長條圖，以及這段期間用到的工具">
  <img src="docs/images/zh-TW/limits.png" width="30%" alt="額度：各帳號的額度、點數餘額與訂閱">
</p>
<p align="center">
  <img src="docs/images/zh-TW/widgets.png" width="45%" alt="兩種主畫面小工具：所有額度，以及包含今日 token 與成本的摘要">
  <img src="docs/images/zh-TW/live.png" width="45%" alt="Live 模式的通知：剩餘 18% 與重置時間，附進度條與停止按鈕">
</p>
<p align="center"><sub>總覽、趨勢、額度、四種小工具中的兩種，以及 Live 通知。圖片使用 App 內建的範例資料。</sub></p>

## 功能

- **總覽**：最快用完的額度、依重置時間排列的其他額度，以及今天的 token 數與估計成本。要顯示哪些區塊、怎麼排序，以及顯示哪些帳號與額度，都可以自訂。
- **用量**：依工具、模型、專案與會話查看 token 用在哪裡，可以搜尋；另有整體或單一工具、模型的每日趨勢，以及 12 個月的月曆與輸出速度。
- **額度**：各服務帳號的額度與重置時間、餘額與支出上限，以及記錄在 hub 上的訂閱。
- **裝置**：哪些電腦正在回報，哪些已經停止回報。
- **Live 模式**：在你設定的時間內，用一則通知即時追蹤一個額度，可以優先顯示剩餘量或目前的 token 速度；也可以只看 token 速度，有模型在工作時才顯示，並列出是哪些模型，需要時也能列出是哪台電腦。Android 16 以上還會顯示在狀態列與鎖定畫面，系統允許時也會進入手機品牌的膠囊。快速設定磚可以直接開始或停止。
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
