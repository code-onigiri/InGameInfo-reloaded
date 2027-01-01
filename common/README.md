# common

各版の独立した Gradle プロジェクトが `gradle/common.gradle` を通じて次を取り込みます。
Java は最も古い対象版に合わせて Java 17 で書きます。

- `src/main/java/`：HUD の行とアイコンの配置、式とタグの評価、XML / JSON / TXT の
  読み書き、連携 SPI、各版で同じ API を使える MOD 連携
- `src/main/resources/`：既定の HUD と各言語の翻訳
- `src/test/java/`：`./gradlew checkExpressions` で動く HUD 回帰チェック

Forge / NeoForge の API、Mappings、レジストリ API、描画 API はバージョンごとに
異なるため、実際に複数バージョンで同じソースを使える部分だけを抽出します。

## ここへ置かないもの

- `Minecraft` / `ClientLevel` / `Player` の版ごとに異なる API を使うタグ実装
- `GuiGraphics` や `RenderSystem` を使う描画コード
- `ResourceLocation` やレジストリ API に依存する処理
- `mods.toml` / `neoforge.mods.toml` と `pack.mcmeta`

これらは `versions/<version>/` に置きます。

## 抽出の手順

1. 対象バージョンで同一のソースが使えることを確認する。
2. 対象ファイルを `common/src/main/java/` へ移し、各バージョンのコピーを削除する。
3. ルートから `scripts/check-versions.sh` で全版を検証する。

パッケージ名は `df11zomgraves.ingameinfo` を維持し、SPI の完全修飾名を変えないで
ください。他 MOD の `META-INF/services` が壊れます。

## 関連文書

- [アーキテクチャ](../docs/ARCHITECTURE.md)
- [1.12.2 との互換性](../docs/COMPATIBILITY.md)
- [描画テスト](../docs/RENDER_TEST.md)
