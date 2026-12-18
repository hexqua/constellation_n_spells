# 既知の問題

## 未解決 — NeoForge の被弾キャンセルで DamageContainer が残る

採用中の NeoForge 21.1.265 では、`LivingIncomingDamageEvent` がキャンセルされると、対象エンティティの内部に作成された `DamageContainer` が取り除かれない。Taurus Shell が耐久を削って防いだ一撃と、20 tick の保護中に耐久を消費せず防いだ追撃の両方が該当する。他 MOD による同じイベントのキャンセルも同様。

残ったコンテナは対象エンティティがアンロードされるまでメモリに保持される。長時間ロードされるエンティティでキャンセルが繰り返される場合、サーバーのメモリ使用量と GC の負荷が増える。

この実装では互換パッチを適用していない。NeoForge 1.21.1 向けの修正版が正式配布された時点で、修正の収録を確認し、開発用の依存バージョンと配布時のサポート下限を見直す。

[NeoForge の報告 #3793](https://github.com/neoforged/NeoForge/issues/3793)・[1.21.1 へのバックポート PR #3848](https://github.com/neoforged/NeoForge/pull/3848)
