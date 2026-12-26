#!/system/bin/sh
(
  until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 5; done
  sleep 10
  pm uninstall org.bootanimationchanger
) >/dev/null 2>&1 &
