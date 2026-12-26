#!/system/bin/sh
# BootAnimationChanger: apply <zip> <id> | reset | status | test [秒] | mount
MODDIR=$(cd "${0%/*}" && pwd)
CUR=$MODDIR/current.zip
IDF=$MODDIR/current.id
LIST="/product/media/bootanimation.zip /product/media/bootanimation-dark.zip /system/media/bootanimation.zip /system/media/bootanimation-dark.zip /oem/media/bootanimation.zip /my_product/media/bootanimation/bootanimation.zip"

# 実在する標準の起動アニメーション (リンクは実体にそろえ、重複を除く)
targets() {
  for t in $LIST $(getprop ro.product.bootanim.file); do
    [ -f "$t" ] && readlink -f "$t"
  done | sort -u
}

is_mounted() { grep -q "/org.bootanimationchanger/current.zip $1 " /proc/self/mountinfo; }

do_mount() {
  [ -s "$CUR" ] || return 0
  for t in $(targets); do
    is_mounted "$t" || mount -o bind "$CUR" "$t"
  done
}

do_umount() {
  for t in $(grep "/org.bootanimationchanger/current.zip " /proc/self/mountinfo | cut -d' ' -f5); do
    umount "$t" 2>/dev/null
  done
}

# このモジュールが再起動後に有効になっているか
active() {
  case "$MODDIR" in */modules_update/*) return 1;; esac
  [ ! -f "$MODDIR/disable" ] && [ ! -f "$MODDIR/remove" ]
}

# init と同じ名前空間で実行する
in_init() { nsenter -t 1 -m -- /system/bin/sh "$MODDIR/ctl.sh" "$1"; }

case "$1" in
  mount) do_mount ;;
  umount) do_umount ;;
  apply)
    [ "$(head -c 2 "$2")" = PK ] || { echo "error=zip"; exit 1; }
    unzip -l "$2" | grep -q 'desc.txt$' || { echo "error=desc"; exit 1; }
    # かぶせたままでも反映されるよう、同じファイルに上書きする
    cat "$2" > "$CUR" && cmp -s "$2" "$CUR" || { echo "error=write"; exit 1; }
    chown 0:0 "$CUR"; chmod 644 "$CUR"
    chcon u:object_r:system_file:s0 "$CUR"
    echo "$3" > "$IDF"
    sync
    active && in_init mount
    echo ok=1
    ;;
  reset)
    in_init umount
    rm -f "$CUR" "$IDF"
    echo ok=1
    ;;
  status)
    echo "module=1"
    active && echo "active=1" || echo "active=0"
    echo "targets=$(targets | wc -l)"
    [ -s "$CUR" ] && echo "current=$(cat "$IDF" 2>/dev/null)"
    n=$(grep -c "/org.bootanimationchanger/current.zip " /proc/1/mountinfo)
    echo "mounted=$n"
    ;;
  test)
    trap '' HUP PIPE
    s=$2; case "$s" in ''|*[!0-9]*) s=8;; esac
    [ "$(getprop sys.boot_completed)" = 1 ] || exit 1
    setprop service.bootanim.exit 0
    setprop service.bootanim.progress 0
    setprop ctl.start bootanim
    sleep "$s"
    setprop service.bootanim.exit 1
    i=0
    while [ "$(getprop init.svc.bootanim)" = running ] && [ $i -lt 6 ]; do sleep 1; i=$((i+1)); done
    [ "$(getprop init.svc.bootanim)" = running ] && setprop ctl.stop bootanim
    echo ok=1
    ;;
  *) echo "usage: ctl.sh apply <zip> <id> | reset | status | test [sec]"; exit 1 ;;
esac
