#!/system/bin/sh
# モジュール一覧の「アクション」ボタン: アプリを開く。無ければ通常の方法で入れてから開く
MODDIR=${0%/*}
PKG=org.bootanimationchanger
if ! pm path --user 0 $PKG >/dev/null 2>&1; then
  echo "- Installing the app"
  T=/data/local/tmp/$PKG.apk
  cp "$MODDIR/system/app/BootAnimationChanger/BootAnimationChanger.apk" $T
  pm install --user 0 -r $T 2>&1
  r=$?
  rm -f $T
  [ $r = 0 ] || { echo "! Could not install the app"; exit 1; }
fi
echo "- Opening BootAnimationChanger"
am start --user 0 -n $PKG/.MainActivity >/dev/null 2>&1
