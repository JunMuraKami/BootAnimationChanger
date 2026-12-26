package org.bootanimationchanger;

import java.io.*;
import java.util.*;

/** モジュールの ctl.sh を root で呼ぶ */
final class Root {
    private static final String ID = "org.bootanimationchanger";
    // 更新待ちのものがあれば、そちらを優先する
    private static final String FIND = "M=/data/adb/modules_update/" + ID + "; [ -f $M/ctl.sh ] || M=/data/adb/modules/" + ID
            + "; if [ ! -f $M/ctl.sh ]; then echo module=0; exit 0; fi; /system/bin/sh $M/ctl.sh ";

    static final class Result {
        boolean root;
        final Map<String, String> v = new HashMap<>();
        boolean ok() { return "1".equals(v.get("ok")); }
        boolean is(String k) { return "1".equals(v.get(k)); }
        int error() {
            if (!root) return R.string.e_root;
            if ("0".equals(v.get("module"))) return R.string.e_module;
            String e = v.get("error");
            return "zip".equals(e) ? R.string.e_zip : "desc".equals(e) ? R.string.e_desc : "write".equals(e) ? R.string.e_write : R.string.e_failed;
        }
    }

    static Result ctl(String args) { return sh(FIND + args); }

    static Result sh(String cmd) {
        Result r = new Result();
        try {
            Process p = new ProcessBuilder("su", "-c", "echo root=1; " + cmd).redirectErrorStream(true).start();
            p.getOutputStream().close();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String l;
                while ((l = in.readLine()) != null) {
                    int i = l.indexOf('=');
                    if (i > 0) r.v.put(l.substring(0, i).trim(), l.substring(i + 1).trim());
                }
            }
            p.waitFor();
            r.root = r.is("root");
        } catch (IOException e) {
            r.root = false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return r;
    }
}
