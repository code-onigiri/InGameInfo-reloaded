# versions

Minecraft のバージョンごとに独立した Gradle プロジェクトを置きます。バージョン間で
Gradle プラグイン・Mappings・Java・ローダー API が違うため、1 つのプロジェクトで
切り替えるのではなく、**ディレクトリを分けて独立にビルド**します。

## 一覧

| ディレクトリ | Minecraft | ローダー | Java | 状態 |
|---|---|---|---|---|
| `1.20.1/` | 1.20.1 | Forge 47.4.28 | 17 | 実装・ビルド・描画テスト済み |
| `1.21.1/` | 1.21.1 | NeoForge 21.1.264 | 21 | 実装・ビルド・描画テスト済み |
| `26.1.2/` | 26.1.2 | NeoForge 26.1.2.122 | 25 | 実装・ビルド・描画テスト済み |
| `26.4.1/` | 26.4.1 | NeoForge 26.4.1.5-beta | 25 | ローダーはベータ版 |

1.20.1 / 1.21.1 / 26.1.2 のすべてで、ビルドと HUD / GUI / エディタ / 計算式
（`{{ ... }}`）の描画まで確認済みです。flake シェルは `mc1201`（JDK 17）、
`mc1211`（JDK 21）、`mc2612` / `mc2641`（JDK 25）の 4 つを用意しています。

## 各バージョンの構成

```
versions/<version>/
├── build.gradle
├── gradle.properties
├── settings.gradle
├── gradle/wrapper/
├── src/main/java/df11zomgraves/ingameinfo/
│   ├── client/         # 設定 GUI・タグ一覧 GUI
│   ├── command/        # /igi コマンド
│   ├── gui/overlay/    # HUD の描画要素
│   ├── handler/        # 設定・イベント・キー
│   ├── integration/    # MOD 連携の実装（リフレクションのみで参照）
│   ├── network/        # サーバーへの値リクエスト
│   ├── tag/            # タグ実装
│   ├── util/
│   └── value/          # 値・書式（Value など）
└── src/main/resources/
    └── META-INF/mods.toml          # NeoForge 版は neoforge.mods.toml
```

1.20.1 は `META-INF/mods.toml`、1.21.1 / 26.1.2 は `META-INF/neoforge.mods.toml` を
使います。
`run/` は開発用の作業ディレクトリで、Git 管理外です。テスト用ワールド・設定・
スクリーンショットのログがここに出ます。

`{{ ... }}` の計算式を評価する `Expression` は [`common/src/main/java/`](../common/src/main/java/)
にあり、各バージョンの Gradle プロジェクトが取り込みます。`Value#replaceVariables` は
式と従来の `{tag}` を置換します。書式は [docs/EXPRESSIONS.md](../docs/EXPRESSIONS.md) にあります。

## ビルド

```bash
# リポジトリのルートで
nix develop .#mc1201 -c bash -c 'cd versions/1.20.1 && ./gradlew build'
nix develop .#mc1211 -c bash -c 'cd versions/1.21.1 && ./gradlew build'
nix develop .#mc2612 -c bash -c 'cd versions/26.1.2 && ./gradlew build'
nix develop .#mc2641 -c bash -c 'cd versions/26.4.1 && ./gradlew build'
```

成果物は `versions/<version>/build/libs/ingameinforeloaded-2.9.2.108.jar` です。1.20.1 は
Forge 47.4.28、1.21.1 は NeoForge 21.1.264、26.1.2 は NeoForge 26.1.2.122 の
クライアントに入れて使います。クライアント専用のため、dedicated server では Forge が
読み込みをスキップし、NeoForge もクライアント GUI を読み込みません。開発用クライアントは
次で起動します。

```bash
nix develop .#mc1201 -c bash -c 'cd versions/1.20.1 && ./gradlew runClient'
nix develop .#mc1211 -c bash -c 'cd versions/1.21.1 && ./gradlew runClient'
nix develop .#mc2612 -c bash -c 'cd versions/26.1.2 && ./gradlew runClient'
nix develop .#mc2641 -c bash -c 'cd versions/26.4.1 && ./gradlew runClient'
```

1.21.1 / 26.1.2 の ModDevGradle は Gradle の `--args` を受け付けません。ヘッドレスで
ワールドを指定する場合は `./gradlew runClient -PquickPlayWorld=RenderTest` を使います。

Nix を使わない場合は JDK 17 / 21 / 25 のいずれかと、1.20.1 / 1.21.1 は Gradle 8.8、
26.1.2 は Gradle 9.8.2 を用意し、`GRADLE_USER_HOME` を書き込み可能な場所に向けて
ください。

## 新しいバージョンの追加

1. 対象バージョンの Forge / NeoForge MDK を取得し、`versions/<version>/` に
   `build.gradle`、`gradle.properties`、`settings.gradle`、wrapper を置く。
2. `flake.nix` の `mc<version>` シェルを、そのバージョンが要求する JDK に合わせる。
3. `mods.toml`（NeoForge は `neoforge.mods.toml`）の `modId` は
   `ingameinforeloaded` のまま、バージョンだけ変える。
4. `docs/COMPATIBILITY.md` の表をコピーし、そのバージョンの差分を追記する。
5. `scripts/render-test.sh` 用のワールドを `versions/<version>/run/saves/RenderTest`
   に用意し、HUD と GUI を確認する。
6. 複数バージョンで同じコードが動く部分だけを `common/` へ移す。

共有ソースの扱いは [common/README.md](../common/README.md) を参照してください。

## バージョン固有の注意

- **1.20.1**: 公式 Mappings、Forge 47.4.28、Java 17。`ModLoadingContext.get()` は
  非推奨だが動作する（ビルド時に警告）。Config Screen は Forge の
  `ConfigScreenHandler.ConfigScreenFactory`。
- **1.21.1**: NeoForge 21.1.264、ModDevGradle 2.0.148、Java 21、公式 Mappings。
  ネットワークは `CustomPacketPayload`、GUI イベントは `RenderGuiLayerEvent`、
  Config Screen は `IConfigScreenFactory`。`Screen#render` が背景描画を自分で呼ぶ、
  `EditBox#moveCursorToEnd(boolean)` になるなどの API 差を吸収済み。
  データパックの関数ディレクトリは単数形（`function`）。
  設定の `defaultSeedInServer` だけ文字列で保存する（TOML の整数が 32bit のため）。
- **26.1.2**: NeoForge 26.1.2.122、ModDevGradle 2.0.148、Java 25、Gradle 9.8.2、
  公式 Mappings。`ResourceLocation` が `Identifier`、`GuiGraphics` が
  `GuiGraphicsExtractor` に改名。`Screen#render` は `extractRenderState` になり、
  入力は `MouseButtonEvent` / `KeyEvent` のレコード、選択リストの行は
  `extractContent`、チャットは `addClientSystemMessage`、キーカテゴリは
  `KeyMapping.Category` を使う。テキスト色はアルファを含む ARGB で指定する
  （6 桁指定は透明になる）。`pack.mcmeta` は `min_format` / `max_format` が必須。
  既定設定はリソースパックが揃ってから `ConfigReloadListener` が読み込む。
  foojay-resolver-convention は 1.0.0 を使う（0.8.0 は Gradle 9 で失敗）。

## 任意 MOD 連携

`integration/` の各クラスはリフレクションだけで実装し、Minecraft の `Player` /
`ItemStack` 以外の型をコンパイル時に参照しません。`IntegrationLoader` が
`ModList.isLoaded(modId)` で判定し、入っている MOD のタグだけ登録します。

対応 MOD、タグ名、旧名の別名、値の確認状況は
[docs/COMPATIBILITY.md](../docs/COMPATIBILITY.md) の「MOD 連携タグ」と
「動作確認状況」にまとめています。開発クライアントへ MOD を入れる手順は
[docs/DEBUG_MODS.md](../docs/DEBUG_MODS.md) を参照してください。

## テスト

`scripts/check-versions.sh` は各版の wrapper を検出し、対応する Nix シェルで `check` を実行します。
対象を限定する例は `scripts/check-versions.sh 1.21.1 26.4.1`。各版のディレクトリで
`./gradlew checkExpressions` を実行すると HUD の回帰チェックだけを実行できます。
新しい版も `gradle/common.gradle`（NeoForge は `gradle/neoforge.gradle` 経由）を適用し、
`.github/workflows/build.yml` のマトリックスに追加してください。

描画テストの手順は [docs/RENDER_TEST.md](../docs/RENDER_TEST.md) にあります。各
バージョンで `hud-<version>.png` を撮り、比較します。

```bash
GRADLE_USER_HOME=/tmp/gradle-home \
  nix develop .#mc1201 -c scripts/render-test.sh 1.20.1 RenderTest
GRADLE_USER_HOME=/tmp/gradle-home \
  nix develop .#mc1211 -c scripts/render-test.sh 1.21.1 RenderTest
GRADLE_USER_HOME=/tmp/gradle-home \
  nix develop .#mc2612 -c scripts/render-test.sh 26.1.2 RenderTest
```

## 関連文書

- [リポジトリ README](../README.md)
- [ドキュメント案内](../docs/README.md)
- [アーキテクチャ](../docs/ARCHITECTURE.md)
- [1.12.2 との互換性](../docs/COMPATIBILITY.md)
- [描画テスト](../docs/RENDER_TEST.md)
