#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../apps/emulator/source" && pwd)"
bash "$(dirname "$0")/../.github/scripts/build-emulator.sh"
cd "$ROOT"
mkdir -p test-out
javac --release 8 -encoding UTF-8 -cp "out:stubout:lib/asm-3.2.jar" -d test-out test/com/che779/emu/IpcServerJsonTest.java
java -cp "test-out:out:stubout:lib/asm-3.2.jar" com.che779.emu.IpcServerJsonTest
# Kiểm thử lớp dữ liệu 1.4.0 (mã hóa mật khẩu, chuyển đổi định dạng cũ, sao lưu, khôi phục, xuất/nhập)
javac --release 8 -encoding UTF-8 -cp "out:stubout:lib/asm-3.2.jar" -d test-out test/org/microemu/app/DataStoreTest.java test/org/microemu/app/MigrateLinuxTest.java test/org/microemu/app/BundleTest.java
CP="test-out:out:stubout:lib/asm-3.2.jar"
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$CP" org.microemu.app.DataStoreTest
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$CP" org.microemu.app.BundleTest
H="$(mktemp -d)"
env -u APPDATA java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Duser.home="$H" -cp "$CP" org.microemu.app.MigrateLinuxTest v1
rm -rf "$H"
