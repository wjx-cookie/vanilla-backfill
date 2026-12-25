# Via 协作映射层

与 ViaFabric / ViaBackwards 一起装时，协议翻译归 Via、内容供给归本模组。`backfill-id-mappings.json` 列出 1.21.1 客户端已经以 minecraft 命名空间注册了真实内容的 26.4 id，供 `plugins/ViaBackwards/` 映射覆盖消费，避免 ViaBackwards 官方口径的「相似物替代」。

- target_protocol 767（1.21.1）、server_protocol 778（26.4）
- 本模组保持协议 767 与原 login，不改 Via 的类
- 由 `.github/scripts/gen_via_mappings.py` 生成，verify 5r 轴核对
