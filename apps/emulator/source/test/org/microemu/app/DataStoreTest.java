package org.microemu.app;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.List;

/** Kiểm thử lớp dữ liệu 1.4.0: mã hóa mật khẩu, chuyển đổi định dạng cũ, sao lưu, ghi nguyên tử. */
public class DataStoreTest {
	static int fails = 0;

	static void check(boolean ok, String name) {
		System.out.println((ok ? "PASS " : "FAIL ") + name);
		if (!ok) {
			fails++;
		}
	}

	static String read(File f) throws Exception {
		return new String(Files.readAllBytes(f.toPath()), "UTF-8");
	}

	public static void main(String[] a) throws Exception {
		File tmp = Files.createTempDirectory("che779test").toFile();
		System.setProperty("che779.data", tmp.getAbsolutePath());

		// 1) Secret khóa cục bộ
		String e = Secret.enc("matkhau|la!");
		check(e.startsWith("enc1:") && !e.contains("matkhau"), "enc1 không chứa mật khẩu thô");
		check("matkhau|la!".equals(Secret.dec(e)), "dec(enc(x)) == x");
		check("cu".equals(Secret.dec("cu")), "mật khẩu cũ không tiền tố được giữ nguyên");
		check("".equals(Secret.dec(e.substring(0, e.length() - 4) + "AAAA")), "dữ liệu bị sửa -> chuỗi rỗng");
		check(new File(tmp, ".key").length() == 32, "tệp .key 32 byte");
		check(!Secret.enc("x").equals(Secret.enc("x")), "mỗi lần mã hóa IV khác nhau");

		// 2) Secret cụm mật khẩu
		String p = Secret.encWithPass("abc", "cum1".toCharArray());
		check("abc".equals(Secret.decWithPass(p, "cum1".toCharArray())), "cụm mật khẩu đúng");
		check(Secret.decWithPass(p, "sai".toCharArray()) == null, "cụm mật khẩu sai -> null");

		// 3) chuyển đổi proxies.txt cũ
		File pf = new File(tmp, "proxies.txt");
		FileOutputStream o = new FileOutputStream(pf);
		o.write("1.2.3.4|8080|user|passcu|HTTP\n".getBytes("UTF-8"));
		o.close();
		ProxyManager.load();
		check(ProxyManager.all().size() == 1 && "passcu".equals(ProxyManager.all().get(0).pass), "đọc proxies.txt cũ");
		String after = read(pf);
		check(after.startsWith(DataStore.HEADER) && after.contains("enc1:") && !after.contains("passcu"),
				"ghi lại có tiêu đề + mật khẩu mã hóa");
		File[] bk = DataStore.backupRoot().listFiles();
		boolean oldKept = false;
		if (bk != null && bk.length > 0) {
			File old = new File(bk[0], "proxies.txt");
			oldKept = old.isFile() && read(old).contains("passcu");
		}
		check(oldKept, "bản cũ được sao lưu vào backup/");
		ProxyManager.all().clear();
		ProxyManager.load();
		check(ProxyManager.all().size() == 1 && "passcu".equals(ProxyManager.all().get(0).pass),
				"đọc lại bản mới giải mã đúng");
		check(!new File(tmp, "proxies.txt.tmp").exists(), "không còn tệp .tmp");

		// 4) prune giữ tối đa KEEP
		File root = DataStore.backupRoot();
		for (int i = 0; i < 8; i++) {
			new File(root, "20200101-00000" + i).mkdirs();
		}
		DataStore.prune(root);
		List<File> l = DataStore.listBackups();
		check(l.size() == DataStore.KEEP, "giữ đúng " + DataStore.KEEP + " bản sao lưu (còn " + l.size() + ")");

		// 5) khôi phục
		File dir = l.get(0);
		new File(dir, "proxies.txt").delete();
		Files.write(new File(dir, "tabs.txt").toPath(), "ui=2\n".getBytes("UTF-8"));
		String msg = DataStore.restore(dir);
		check(msg.startsWith("Đã khôi phục") && new File(tmp, "tabs.txt").isFile(), "khôi phục tệp");

		System.out.println(fails == 0 ? "DataStore tests: PASS" : "DataStore tests: FAIL (" + fails + ")");
		System.exit(fails == 0 ? 0 : 1);
	}
}
