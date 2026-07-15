# WorldRealTime

Minecraft のワールド時刻を、現実世界の時刻に同期する Paper サーバー向けプラグインです。

指定したタイムゾーンの現在時刻を Minecraft の時刻へ変換し、サーバー内の昼夜に反映します。日本時間はもちろん、`UTC` や `America/New_York` などの IANA タイムゾーンにも対応しています。

## 機能

- 現実の時刻と Minecraft の時刻を自動同期
- IANA タイムゾーンを指定可能
- 全ワールド、または指定したワールドだけを同期
- 同期間隔をサーバー tick 単位で設定可能
- 同期中のバニラの時間経過（`doDaylightCycle`）を停止可能
- コマンドから現在の設定と Minecraft 時刻を確認
- サーバーを再起動せずに設定を再読み込み

## 動作環境

- Paper API 1.21.1
- Java 21

> [!NOTE]
> 現在のビルド対象は Paper 1.21.1 です。ほかのバージョンでの動作は確認していません。

## インストール

1. `world-real-time-1.0.0.jar` を Paper サーバーの `plugins` フォルダーへ配置します。
2. サーバーを起動、または再起動します。
3. 必要に応じて `plugins/WorldRealTime/config.yml` を編集します。
4. `/worldrealtime reload` を実行して設定を反映します。

## 使い方

インストールすると、デフォルトではサーバーマシンのタイムゾーンを使い、読み込まれているすべてのワールドを1秒ごとに同期します。

日本時間に固定し、`world` だけを同期する場合は、`plugins/WorldRealTime/config.yml` を次のように変更します。

```yaml
timezone: "Asia/Tokyo"
sync-interval-ticks: 20
worlds:
  - "world"
disable-daylight-cycle: true
log-status: true
```

変更後、次のコマンドで設定を再読み込みします。

```text
/worldrealtime reload
```

### 現実時刻と Minecraft 時刻の対応

| 現実時刻 | Minecraft tick | ワールド内の時刻 |
| --- | ---: | --- |
| 06:00 | 0 | 日の出 |
| 12:00 | 6,000 | 正午 |
| 18:00 | 12,000 | 日没 |
| 00:00 | 18,000 | 真夜中 |

時刻は1日を通して連続的に変換されます。たとえば、現実時刻が 09:00 の場合は Minecraft 時刻が 3,000 になります。

## 設定

デフォルトの `config.yml` は次のとおりです。

```yaml
# IANA time zone ID. Examples: Asia/Tokyo, UTC, America/New_York.
# Use "system" to follow the server machine's default time zone.
timezone: "system"

# How often to sync world time, in server ticks. 20 ticks is about 1 second.
sync-interval-ticks: 20

# Worlds to sync. Leave empty to sync every loaded world.
worlds: []

# Keep vanilla daylight cycling disabled while this plugin is active.
disable-daylight-cycle: true

# If true, show one log line every time the plugin starts or reloads.
log-status: true
```

| 項目 | デフォルト値 | 説明 |
| --- | --- | --- |
| `timezone` | `"system"` | 同期に使うタイムゾーンです。`system` はサーバーマシンの設定を使用します。IANA タイムゾーン ID（`Asia/Tokyo`、`UTC` など）も指定できます。 |
| `sync-interval-ticks` | `20` | 同期する間隔です。20 tick は通常約1秒です。1未満を指定した場合は1として扱われます。 |
| `worlds` | `[]` | 同期対象のワールド名です。空の場合は、読み込まれているすべてのワールドを対象にします。 |
| `disable-daylight-cycle` | `true` | `true` の場合、同期対象ワールドの `doDaylightCycle` を無効にして、バニラの時間経過によるずれを防ぎます。 |
| `log-status` | `true` | `true` の場合、プラグインの起動時と再読み込み時に同期設定をコンソールへ出力します。 |

無効なタイムゾーンを指定した場合は警告をログへ出力し、サーバーマシンのタイムゾーンを使用します。

## コマンド

`/worldrealtime` は `/wrt` でも実行できます。

| コマンド | 説明 |
| --- | --- |
| `/worldrealtime status` | 現在のタイムゾーン、Minecraft 時刻、同期間隔、対象ワールドなどを表示します。引数を省略した場合もこの動作になります。 |
| `/worldrealtime reload` | `config.yml` を再読み込みし、同期処理を再起動します。 |

## 権限

| 権限 | デフォルト | 説明 |
| --- | --- | --- |
| `worldrealtime.command` | OP | WorldRealTime のコマンド実行を許可します。 |

## ソースからビルド

Java 21 と Gradle を用意し、リポジトリのルートで次のコマンドを実行します。

```bash
gradle build
```

ビルドされた jar は次の場所に生成されます。

```text
build/libs/world-real-time-1.0.0.jar
```

## 注意事項

- `disable-daylight-cycle: true` で一度無効化された `doDaylightCycle` は、設定変更やプラグイン停止時に自動では元へ戻りません。必要な場合は各ワールドで手動設定してください。
- 現実の1日を Minecraft の1日に対応させるため、Minecraft 内の太陽や月は現実と同じ速さで動きます。
