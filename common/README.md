# common

`src/main/java/` には、Minecraft のバージョンに依存しない共有ソースを置きます。
現在は HUD の計算式を評価する `Expression` を共有しています。各バージョンの
独立した Gradle プロジェクトがこのディレクトリをコンパイルします。

Forge / NeoForge の API、Mappings、レジストリ API、描画 API はバージョンごとに
異なるため、実際に複数バージョンで同じソースを使える部分だけを抽出します。

## 将来ここへ置く候補

- XML / JSON / TXT パーサーとプリンターのうち、バージョン非依存な部分
- `Value` / `Operation` の評価ロジックとタグ名の定数
- MOD 連携 SPI のインターフェース（`InGameInfoPlugin`）
- 表示定義のデータモデル（`Map<Alignment, List<List<Value>>>` 相当）
- バージョン非依存のユーティリティ（色コード、数値丸め、文字列分割）

## ここへ置かないもの

- `Minecraft` / `ClientLevel` / `Player` を直接参照するタグ実装
- `GuiGraphics` や `RenderSystem` を使う描画コード
- `ResourceLocation` やレジストリ API に依存する処理
- `mods.toml` / `neoforge.mods.toml`、Gradle スクリプト、言語ファイル

これらは `versions/<version>/` に置きます。

## 抽出の手順

1. 対象バージョンで同一のソースが使えることを確認する。
2. 対象ファイルを `common/src/main/java/` へ移し、各バージョンのコピーを削除する。
3. 対象バージョンでコンパイルを確認する。

パッケージ名は `df11zomgraves.ingameinfo` を維持し、SPI の完全修飾名を変えないで
ください。他 MOD の `META-INF/services` が壊れます。

## 関連文書

- [アーキテクチャ](../docs/ARCHITECTURE.md)
- [1.12.2 との互換性](../docs/COMPATIBILITY.md)
- [描画テスト](../docs/RENDER_TEST.md)
