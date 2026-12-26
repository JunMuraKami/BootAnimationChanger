#!/system/bin/sh
# アプリはシステムアプリとして重ねてある。重ねられない環境 (KernelSU の一部など) でだけ、1回通常の方法で入れる
MODDIR=${0%/*}
APK=$MODDIR/system/app/BootAnimationChanger/BootAnimationChanger.apk
[ -f "$MODDIR/.tried" ] && exit 0
until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 5; done
sleep 10
pm path org.bootanimationchanger >/dev/null 2>&1 && exit 0
touch "$MODDIR/.tried"
cp "$APK" /data/local/tmp/org.bootanimationchanger.apk
pm install -r /data/local/tmp/org.bootanimationchanger.apk >/dev/null 2>&1
rm -f /data/local/tmp/org.bootanimationchanger.apk
