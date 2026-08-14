# GYM Platform — Documentation

Tài liệu chia 2 bản ngôn ngữ. Documentation is split into two language versions.

- 🇻🇳 **Tiếng Việt (canonical / nguồn chuẩn):** [`vi/`](vi/)
- 🇬🇧 **English (translation):** [`en/`](en/)

> Tiếng Việt là bản canonical: khi nội dung thay đổi, cập nhật `vi/` trước rồi đồng bộ `en/`.
> Vietnamese is canonical: update `vi/` first, then sync `en/`.
> Code identifiers, status enums, table/schema names stay in English in both versions.

## Cấu trúc / Structure

```text
gym-platform-docs/
├── vi/                      # Bản tiếng Việt (canonical)
│   ├── business/            # business-rules, domain-map, glossary, status-flow, BRD
│   ├── architecture/        # guidelines, architecture-overview, solution-architecture
│   │   └── data-model/      # README, module-schemas, p1..p9
│   ├── modules/             # member-kyc, checkin, booking-engine, ...
│   ├── api/                 # danh mục endpoint theo nghiệp vụ (VI canonical)
│   ├── decisions/           # ADR-0001 .. ADR-0015
│   └── dev-notes/
└── en/                      # English version (mirror of vi/)
```

## Trạng thái dịch / Translation status

| Section | vi/ | en/ |
|---|---:|---:|
| business | 5 ✅ | 5 ✅ |
| architecture, gồm data-model | 25 ✅ | 25 ✅ |
| modules | 17 ✅ | 17 ✅ |
| decisions / ADR | 15 ✅ | 15 ✅ |
| dev-notes | 2 ✅ | 1 ✅; ghi chú local không cần dịch |
| API business catalog | 10 ✅ | 0 ⏳; nợ tài liệu có chủ đích |

Trước khi thêm API business catalog, số thực tế là **64 file VI / 63 file EN**.
Chênh lệch một file là ghi chú nội bộ
`vi/dev-notes/2026-07-02-keycloak-local-setup.md`, không cần dịch.

Sau khi thêm 10 file catalog tiếng Việt, trạng thái hiện tại là **74 file VI / 63 file EN**.
Bản EN của catalog được ghi nhận là nợ tài liệu có chủ đích; VI vẫn là canonical.
Sơ đồ kiến trúc dùng chung ở [`diagrams/`](diagrams/).
