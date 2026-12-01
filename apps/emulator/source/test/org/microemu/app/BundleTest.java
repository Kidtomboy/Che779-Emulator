package org.microemu.app;

import java.io.File;

/** Kiểm thử đổi mật khẩu proxy khi xuất/nhập bộ dữ liệu. */
public class BundleTest {
	static int fail = 0;

	static void check(String n, boolean ok) {
		System.out.println((ok ? "PASS " : "FAIL ") + n);
		if (!ok) {
			fail++;
		}
	}

	public static void main(String[] a) throws Exception {
		File h = File.createTempFile("che", "");
		h.delete();
		h.mkdirs();
		System.setProperty("che779.data", h.getPath());
		String pr = "#che779 schema=2\n1.2.3.4|80|u|" + Secret.enc("bimat") + "|HTTP\n";
		char[] pw = "cum".toCharArray();
		String ex = DataTools.convertPasswords("proxies.txt", pr, true, pw);
		check("xuất: không còn enc1 và không lộ mật khẩu", !ex.contains("enc1:") && !ex.contains("bimat") && ex.contains("encp1:"));
		String back = DataTools.convertPasswords("proxies.txt", ex, false, pw);
		check("nhập: về enc1 đúng mật khẩu", Secret.dec(back.split("\n")[1].split("\\|")[3]).equals("bimat"));
		String none = DataTools.convertPasswords("proxies.txt", pr, true, new char[0]);
		check("cụm trống: bỏ mật khẩu", none.split("\n")[1].split("\\|", -1)[3].equals(""));
		String wrong = DataTools.convertPasswords("proxies.txt", ex, false, "sai".toCharArray());
		check("sai cụm mật khẩu: mật khẩu rỗng, không lỗi", Secret.dec(wrong.split("\n")[1].split("\\|", -1)[3]).equals(""));
		System.out.println(fail == 0 ? "Bundle tests: PASS" : "Bundle tests: FAIL");
		System.exit(fail == 0 ? 0 : 1);
	}
}
