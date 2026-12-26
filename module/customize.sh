# 本体が日本語なら日本語、それ以外は英語で表示する
L=$(settings get system system_locales 2>/dev/null)
case "$L" in ''|null) L=$(getprop persist.sys.locale); [ -n "$L" ] || L=$(getprop ro.product.locale) ;; esac
case "$L" in ja*) JA=1 ;; *) JA=0 ;; esac
say() { if [ $JA = 1 ]; then ui_print "$2"; else ui_print "$1"; fi; }

OLD=/data/adb/modules/$MODID
# 更新のときは、選んである起動アニメーションを引き継ぐ
if [ -s "$OLD/current.zip" ]; then
  cp "$OLD/current.zip" "$OLD/current.id" "$MODPATH/" 2>/dev/null
  say "- Keeping the selected boot animation" "- 選択中の起動アニメーションを引き継ぎます"
fi

n=0
for t in /product/media/bootanimation.zip /system/media/bootanimation.zip /oem/media/bootanimation.zip /my_product/media/bootanimation/bootanimation.zip; do
  [ -f "$t" ] && { say "- Stock boot animation: $t" "- 標準の起動アニメーション: $t"; n=1; }
done
[ $n = 1 ] || say "! No stock boot animation found. It may not work on this ROM" "! 標準の起動アニメーションが見つかりません。このROMでは変わらない可能性があります"

# KernelSU はメタモジュールが無いと system を重ねられず、service.sh が通常の方法でアプリを入れる
if [ -n "$KSU" ] && [ ! -e /data/adb/metamodule ]; then
  say "- The app is installed after the reboot" "- アプリは再起動後に入ります"
  say "  No metamodule found: Google Play Protect may show a warning." "  メタモジュールがないため、Google Playプロテクトの警告が出ることがあります。"
  say "  Check it and choose whether to install the app." "  内容を確認して、入れるかどうかを選んでください。"
  say "  If the app is missing, tap this module's Action button." "  アプリが入らなかったときは、このモジュールの「アクション」ボタンで入れ直せます。"
else
  say "- The app appears automatically after the reboot" "- アプリは再起動後に自動で入ります"
fi

set_perm_recursive "$MODPATH" 0 0 0755 0644
[ -f "$MODPATH/current.zip" ] && chcon u:object_r:system_file:s0 "$MODPATH/current.zip"
say "- 1. Reboot" "- 1. 再起動してください"
say "- 2. Allow root access for BootAnimationChanger in your superuser app" "- 2. スーパーユーザーアプリでBootAnimationChangerのroot権限を許可してください"
[ -n "$KSU$APATCH" ] || say "     (Magisk 31+ does not show a permission prompt)" "     (Magisk 31以降は、許可の確認画面が自動では出ません)"
say "- 3. Choose a file in the app" "- 3. アプリでファイルを選んでください"
