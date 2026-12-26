# 与 Via 一起装：验收清单（手动执行，CI 无法自动跑）

口径：协议翻译归 ViaFabric / ViaBackwards，内容供给归本模组；
1.21.1 客户端 + 本 mod + ViaFabric + ViaBackwards 连 26.4 服务端。
`docs/via/backfill-id-mappings.json` 已列出 358 方块 / 304 物品 / 192
精确音效为"客户端已有真实内容，不得替换成相似物"。

## 启动前
1. 用 `target_protocol=767` / `server_protocol=778` 核对 Via 侧配置。
2. 把 `backfill-id-mappings.json` 放到 `plugins/ViaBackwards/` 映射覆盖目录。
3. 确认本 mod 未改协议号、未改 login/configuration 包、未覆盖 Via 的类。

## 必测项
- configuration 阶段：不报 missing entry、不报 registry mismatch。
- 客户端用 `/compute integer 5`、`/environmentattribute get visual/fog_color`、
  `/posteffect add @s minecraft:invert` 后，服务端与客户端状态一致。
- 26.4 服务端下发 `minecraft:invert` 等 5 个后处理 id 时，客户端
  `GameRenderer` 真解析到 `assets/backfill/shaders/post/` 的 PostChain。
- 26.4 服务端下发已落地方块/物品/音效 id 时，客户端显示真实内容，
  **不是** ViaBackwards 的相似物替代。
- 玩家后放一个 26.4 资源包（`pack.mcmeta` 用 min_format/max_format、
  `items/` 物品模型定义）：中间层协商后栈顶可加载，不整体覆盖同名
  `sounds.json` / lang。

## 判定
任一必测项失败即不构成"行为一致"；全部通过才把"一起装实测"从
`docs/known_diffs.md` 的未跑项里划掉。此清单本身不自动执行，
受 runner 网络与取 26.4 服务端 jar 限制。
