package org.microemu.app;

import java.io.File;
import java.nio.file.Files;

/** Kiểm thử chép dữ liệu ~/.che779 (trước 1.4.0) sang thư mục riêng của từng bản. Chạy với -Duser.home=<tạm>. */
public class MigrateLinuxTest {
	public static void main(String[] a) throws Exception {
		File home = new File(System.getProperty("user.home"));
		File base = new File(home, ".che779");
		new File(base, "suite-Game_tab1").mkdirs();
		new File(base, "suite-Game").mkdirs();
		Files.write(new File(base, "suite-Game_tab1/rs").toPath(), "v2".getBytes());
		Files.write(new File(base, "suite-Game/rs").toPath(), "v1".getBytes());
		Files.write(new File(base, "Che779V2.xml").toPath(), "<v2/>".getBytes());
		Files.write(new File(base, "tabs.txt").toPath(), "ui=2\n".getBytes());
		Files.write(new File(base, "che779.xml").toPath(), "<v1/>".getBytes());
		boolean v2 = false; // P1 chỉ có bản V1 (APP_DIR cố định)
		// thư mục đích đã được script tạo sẵn (có filesystem rỗng) vẫn phải nhận dữ liệu cũ
		new File(base, Che779.APP_DIR + "/filesystem/e").mkdirs();
		File d = Che779.dataDir();
		boolean ok;
		if (v2) {
			ok = d.getName().equals("Che779-EmulatorV2") && new File(d, "Che779V2.xml").isFile()
					&& new File(d, "tabs.txt").isFile() && new File(d, "suite-Game_tab1/rs").isFile()
					&& !new File(d, "suite-Game").exists() && !new File(d, "che779.xml").exists();
		} else {
			ok = d.getName().equals("Che779-Emulator") && new File(d, "che779.xml").isFile()
					&& new File(d, "suite-Game/rs").isFile() && !new File(d, "suite-Game_tab1").exists()
					&& !new File(d, "tabs.txt").exists();
		}
		boolean kept = new File(base, "tabs.txt").isFile() && new File(base, "che779.xml").isFile();
		System.out.println((ok && kept ? "PASS" : "FAIL") + " chép dữ liệu cũ sang " + d.getName() + " (bản cũ được giữ nguyên: " + kept + ")");
		System.exit(ok && kept ? 0 : 1);
	}
}
