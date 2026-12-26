# BootAnimationChanger

[English](README.md)

カスタムROMの起動アニメーションを変えるrootモジュールと、専用アプリのセットです。アプリでファイルを選んで再起動すると、起動画面に表示されます。システムのファイルは書き換えず、選んだファイルを標準のファイルに重ねるだけなので、モジュールを削除すれば標準に戻ります。

## 使えるファイル

- `bootanimation` / `bootanimation.zip`: そのまま取り込みます
- `.mtz`（Xiaomi / HyperOS のテーマ）: 中の `bootanimation` を取り出します

アニメーションは付属していません。使う権利のあるファイルを使ってください。

## 必要なもの

- Android 10以降
- Magisk 20.4以降、またはKernelSU
- 標準の起動アニメーションが次のどこかにあるROM
  - `/product/media/bootanimation.zip`
  - `/system/media/bootanimation.zip`
  - `/oem/media/bootanimation.zip`
  - `/my_product/media/bootanimation/bootanimation.zip`（ColorOS系のROM）

## 使い方

1. root管理アプリでモジュールのzipを入れて、再起動します。アプリは自動で入ります。
   - KernelSUでHybrid Mountなどのメタモジュールがない場合は、再起動後に通常の方法でアプリを入れるため、Google Playプロテクトの警告が出ることがあります。アプリが入らなかったときは、モジュールの「アクション」ボタンで入れ直せます。
2. スーパーユーザーアプリで、BootAnimationChangerのroot権限を許可します。Magisk 31以降は確認画面が出ません。KernelSUでは、システムアプリを表示しないと一覧に出ないことがあります。
3. アプリを開いてファイルを選び、「これを選ぶ」を押します。

元に戻すときは「標準に戻す」を押すか、モジュールを削除します。モジュールを削除すると、アプリも消えます。

## 注意事項

- アプリは通常、モジュールがシステムアプリとして追加するため、**Google Playプロテクトの導入時の確認を通りません**。ソースはすべてこのリポジトリにあります。
- rootは、アニメーションの設定・復元・試し再生と、再起動にだけ使います。
- ColorOS系のROMでは、位置と速度が正しくなるように、設定するときに`desc.txt`の1行目を書き換えます。取り込んだファイルは変わりません。

## 動作確認

| ROM | root | 版 |
|---|---|---|
| LineageOS 23.2（Android 16） | Magisk alpha 31 | v1.9 |
| ColorOS 16の移植ROM（Android 16） | KernelSU Next + Hybrid Mount | v1.9 |
| crDroid 12.11（Android 16） | KernelSU 3.2.0（メタモジュールなし） | v1.9 |
| EuclidOS v3.2（Android 16） | Magisk 30.6 | v1.8 |

未確認: APatch、Android 15以前、リカバリーからの導入、ColorOSでの`trim.txt`付きアニメーション。正常に起動しなくなった場合は、セーフモードかリカバリーでモジュールを無効にしてください。

## ビルド

Windows、Python 3、Android SDK（build-tools 31.0.0、platform 31）、Android Studio付属のJDKを使います。場所は`build/build.py`の先頭に書いてあります。

`build/key.pass`に好きなパスワードを書いてから、次を実行します。

```
python build/build.py
```

署名鍵は最初のビルドで作られます。鍵とパスワードはこのリポジトリに入っていません。

## ライセンス

[MIT](LICENSE)
