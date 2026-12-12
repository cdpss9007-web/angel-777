# Angel Porcelain Fly (`angelporcelainfly`) — NeoForge 1.21.1

獨立命名空間 `angelporcelainfly` 的飛行版白瓷天使模組（完全不與原版靜態雕像 `angelporcelain` 衝突，編譯產物 `angelporcelainfly-2.0.0.jar` 可直接共存）。

## 完整整合內容
1. **原始 Blockbench 精細模型與 256×256 Per-Face UV 貼圖**
   - 保留 11 組骨骼階層、16 片放射狀百褶裙、手中的豎琴、多層羽翼與動態反射 Per-Face UV 映射（`AngelPorcelainFlyModel.java` + `angel_porcelain_fly.png`）。
2. **三層白金光與周身漂浮粒子 (`AngelPorcelainFlyEntity.java`)**
   - **背後白金光核心與拖尾**：`#FFFDF0` 過渡至 `#F2CC61` 的 `DustColorTransitionOptions` 光粒。
   - **周身無重力漂浮粒子**：在天使周圍緩慢螺旋上升的細緻金白光塵與 `END_ROD` 星芒微粒。
   - **振翅翼尖微光**：隨翅膀下拍相位從左右翼尖釋放微光。
3. **背後白金光輪與 3D 雕像物品 (`AngelPorcelainFlyRenderer.java` / `AngelPorcelainFlyItemRenderer.java`)**
   - 背後 8 道脈動旋轉的白金光暈（`renderBackPlatinumGoldHalo`）。
   - 手持與物品欄內直接渲染 3D 白瓷天使雕像（無紫黑方塊破圖），對實體 `Shift + 右鍵` 可在飛行與靜止雕像模式間切換。
