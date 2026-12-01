package org.microemu.app;

import java.awt.Component;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.microemu.log.Logger;

/**
 * Các công cụ dữ liệu trong menu (từ 1.4.0): xuất/nhập bộ dữ liệu (.zip), khôi phục từ sao lưu,
 * mở thư mục dữ liệu, xuất báo cáo lỗi.
 */
public final class DataTools {
	/** Tệp được đưa vào bộ dữ liệu. Mật khẩu proxy trong tệp proxy luôn được mã hóa lại bằng cụm mật khẩu. */
	static final String[] BUNDLE_FILES = { "che779.xml", "proxies.txt", "servers.txt" };
	static final long MAX_ENTRY = 5L * 1024 * 1024;

	private DataTools() {
	}

	private static String stamp() {
		return new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
	}

	private static void info(Component p, String msg, String title) {
		JOptionPane.showMessageDialog(p, msg, title, JOptionPane.INFORMATION_MESSAGE);
	}

	private static File choose(Component p, boolean save, String name, String desc, String ext) {
		JFileChooser c = new JFileChooser();
		c.setFileFilter(new FileNameExtensionFilter(desc, ext));
		if (save) {
			c.setSelectedFile(new File(name));
		}
		int r = save ? c.showSaveDialog(p) : c.showOpenDialog(p);
		if (r != JFileChooser.APPROVE_OPTION) {
			return null;
		}
		File f = c.getSelectedFile();
		if (save && !f.getName().toLowerCase().endsWith("." + ext)) {
			f = new File(f.getPath() + "." + ext);
		}
		return f;
	}

	/** Mở thư mục dữ liệu bằng trình quản lý tệp của hệ điều hành. */
	public static void openDataDir(Component parent) {
		File d = Che779.dataDir();
		if (d == null) {
			info(parent, "Không xác định được thư mục dữ liệu.", "Thư mục dữ liệu");
			return;
		}
		d.mkdirs();
		try {
			if (java.awt.Desktop.isDesktopSupported()
					&& java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.OPEN)) {
				java.awt.Desktop.getDesktop().open(d);
				return;
			}
		} catch (Throwable t) {
			Logger.debug("openDataDir", t.toString());
		}
		info(parent, "Thư mục dữ liệu:\n" + d.getAbsolutePath(), "Thư mục dữ liệu");
	}

	// ------------------------------------------------------------------ xuất / nhập bộ dữ liệu
	static byte[] readAll(InputStream in, long max) throws IOException {
		ByteArrayOutputStream bo = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		int n;
		while ((n = in.read(buf)) > 0) {
			bo.write(buf, 0, n);
			if (bo.size() > max) {
				throw new IOException("tệp quá lớn");
			}
		}
		return bo.toByteArray();
	}

	/** Đổi cột mật khẩu (cột 4 của proxies.txt; cột 6 của dòng "id|P|..." trong tab_proxies.txt). */
	static String convertPasswords(String name, String text, boolean toPass, char[] pass) {
		StringBuilder sb = new StringBuilder();
		for (String line : text.split("\n", -1)) {
			String l = line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
			if (l.length() > 0 && !l.startsWith("#")) {
				String[] p = l.split("\\|", -1);
				int idx = -1;
				if (name.equals("proxies.txt") && p.length >= 5) {
					idx = 3;
				} else if (name.equals("tab_proxies.txt") && p.length >= 7 && p[1].equals("P")) {
					idx = 5;
				}
				if (idx >= 0) {
					String plain = toPass ? Secret.dec(p[idx]) : Secret.decWithPass(p[idx], pass);
					if (plain == null) {
						plain = "";
					}
					if (toPass) {
						p[idx] = pass == null || pass.length == 0 ? "" : Secret.encWithPass(plain, pass);
					} else {
						p[idx] = Secret.enc(plain);
					}
					StringBuilder j = new StringBuilder();
					for (int i = 0; i < p.length; i++) {
						if (i > 0) {
							j.append('|');
						}
						j.append(p[i]);
					}
					l = j.toString();
				}
			}
			sb.append(l).append('\n');
		}
		String s = sb.toString();
		return s.endsWith("\n\n") ? s.substring(0, s.length() - 1) : s;
	}

	private static char[] askPass(Component p, String msg) {
		JPasswordField f = new JPasswordField(20);
		int r = JOptionPane.showConfirmDialog(p, new Object[] { msg, f }, "Cụm mật khẩu", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.QUESTION_MESSAGE);
		return r == JOptionPane.OK_OPTION ? f.getPassword() : null;
	}

	public static void exportBundle(Component parent) {
		File data = Che779.dataDir();
		if (data == null) {
			return;
		}
		char[] pass = askPass(parent, "Cụm mật khẩu để mã hóa mật khẩu proxy trong tệp xuất.\n"
				+ "Để TRỐNG = không xuất mật khẩu proxy (an toàn hơn nhưng phải nhập lại).");
		if (pass == null) {
			return;
		}
		File out = choose(parent, true, "che779-bo-du-lieu-" + stamp() + ".zip", "Bộ dữ liệu Che779 (*.zip)", "zip");
		if (out == null) {
			return;
		}
		try {
			ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out));
			try {
				int n = 0;
				for (String name : BUNDLE_FILES) {
					File f = new File(data, name);
					if (!f.isFile()) {
						continue;
					}
					byte[] b = readAll(new FileInputStream(f), MAX_ENTRY);
					String text = new String(b, "UTF-8");
					if (name.equals("proxies.txt")) {
						text = convertPasswords(name, text, true, pass);
					}
					z.putNextEntry(new ZipEntry(name));
					z.write(text.getBytes("UTF-8"));
					z.closeEntry();
					n++;
				}
				z.putNextEntry(new ZipEntry("che779-bundle.txt"));
				z.write(("bundle=1\nschema=" + DataStore.SCHEMA + "\napp=" + Che779.NAME + "\nproxyPass="
						+ (pass.length > 0 ? "encp1" : "none") + "\nfiles=" + n + "\n").getBytes("UTF-8"));
				z.closeEntry();
			} finally {
				z.close();
			}
			info(parent, "Đã xuất bộ dữ liệu:\n" + out.getAbsolutePath(), "Xuất bộ dữ liệu");
		} catch (Throwable t) {
			info(parent, "Xuất lỗi: " + t, "Xuất bộ dữ liệu");
		}
	}

	/** Trả về true nếu đã ghi và cần thoát chương trình để áp dụng. */
	public static boolean importBundle(Component parent) {
		File data = Che779.dataDir();
		File in = choose(parent, false, null, "Bộ dữ liệu Che779 (*.zip)", "zip");
		if (data == null || in == null) {
			return false;
		}
		try {
			ZipFile z = new ZipFile(in);
			try {
				ZipEntry meta = z.getEntry("che779-bundle.txt");
				if (meta == null) {
					info(parent, "Đây không phải bộ dữ liệu Che779 (thiếu che779-bundle.txt).", "Nhập bộ dữ liệu");
					return false;
				}
				String m = new String(readAll(z.getInputStream(meta), 4096), "UTF-8");
				char[] pass = null;
				if (m.contains("proxyPass=encp1")) {
					pass = askPass(parent, "Nhập cụm mật khẩu đã dùng khi xuất:");
					if (pass == null) {
						return false;
					}
				}
				if (JOptionPane.showConfirmDialog(parent,
						"Nhập sẽ GHI ĐÈ cài đặt và proxy hiện tại (bản hiện tại được sao lưu trước)\n"
								+ "rồi chương trình sẽ thoát để áp dụng. Tiếp tục?",
						"Nhập bộ dữ liệu", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
					return false;
				}
				List<String[]> pending = new ArrayList<String[]>();
				Enumeration<? extends ZipEntry> en = z.entries();
				while (en.hasMoreElements()) {
					ZipEntry e = en.nextElement();
					String name = e.getName();
					boolean allowed = false;
					for (String b : BUNDLE_FILES) {
						allowed |= b.equals(name);
					}
					if (!allowed) {
						continue; // chỉ nhận đúng tên trong danh sách, không bao giờ ghi theo đường dẫn trong zip
					}
					String text = new String(readAll(z.getInputStream(e), MAX_ENTRY), "UTF-8");
					if (name.equals("proxies.txt")) {
						text = convertPasswords(name, text, false, pass);
						if (!text.startsWith("#che779")) {
							text = DataStore.HEADER + "\n" + text;
						}
					}
					pending.add(new String[] { name, text });
				}
				for (String[] p : pending) {
					DataStore.writeAtomic(new File(data, p[0]), p[1]);
				}
				info(parent, "Đã nhập " + pending.size() + " tệp. Chương trình sẽ thoát; hãy mở lại.", "Nhập bộ dữ liệu");
				return true;
			} finally {
				z.close();
			}
		} catch (Throwable t) {
			info(parent, "Nhập lỗi: " + t, "Nhập bộ dữ liệu");
			return false;
		}
	}

	/** Trả về true nếu đã khôi phục và cần thoát chương trình để áp dụng. */
	public static boolean restoreBackup(Component parent) {
		List<File> l = DataStore.listBackups();
		if (l.isEmpty()) {
			info(parent, "Chưa có bản sao lưu nào (mỗi lần mở chương trình, lần ghi đầu tiên sẽ tạo bản sao lưu).",
					"Khôi phục");
			return false;
		}
		String[] names = new String[l.size()];
		for (int i = 0; i < names.length; i++) {
			File[] k = l.get(i).listFiles();
			names[i] = l.get(i).getName() + "  (" + (k == null ? 0 : k.length) + " tệp)";
		}
		Object r = JOptionPane.showInputDialog(parent,
				"Chọn bản sao lưu để khôi phục (trạng thái hiện tại được sao lưu trước):", "Khôi phục từ sao lưu",
				JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
		if (r == null) {
			return false;
		}
		int idx = 0;
		for (int i = 0; i < names.length; i++) {
			if (names[i].equals(r)) {
				idx = i;
			}
		}
		String msg = DataStore.restore(l.get(idx));
		info(parent, msg + "\nChương trình sẽ thoát.", "Khôi phục");
		return msg.startsWith("Đã khôi phục");
	}

	// ------------------------------------------------------------------ báo cáo lỗi
	public static void exportReport(Component parent) {
		File data = Che779.dataDir();
		File out = choose(parent, true, "che779-bao-cao-loi-" + stamp() + ".zip", "Báo cáo lỗi (*.zip)", "zip");
		if (out == null || data == null) {
			return;
		}
		try {
			ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out));
			try {
				StringBuilder s = new StringBuilder();
				s.append("Ứng dụng: ").append(Che779.NAME).append('\n');
				s.append("Java: ").append(System.getProperty("java.version")).append(" (").append(System.getProperty("java.vendor"))
						.append(")\n");
				s.append("HĐH: ").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.version"))
						.append(' ').append(System.getProperty("os.arch")).append('\n');
				Runtime rt = Runtime.getRuntime();
				s.append("HEAP: ").append((rt.totalMemory() - rt.freeMemory()) >> 20).append('/').append(rt.maxMemory() >> 20)
						.append(" MB\n");
				s.append("Thư mục dữ liệu: ").append(data).append('\n');
				s.append("Số proxy trong kho: ").append(ProxyManager.all().size()).append(" (không đưa vào báo cáo)\n");
				z.putNextEntry(new ZipEntry("he-thong.txt"));
				z.write(s.toString().getBytes("UTF-8"));
				z.closeEntry();
				for (String name : new String[] { "che779.log", "che779.xml" }) {
					File f = new File(data, name);
					if (!f.isFile()) {
						continue;
					}
					z.putNextEntry(new ZipEntry(name));
					InputStream in = new FileInputStream(f);
					try {
						long skip = Math.max(0, f.length() - 1024 * 1024); // chỉ lấy tối đa 1 MB cuối của log
						if (name.endsWith(".log")) {
							in.skip(skip);
						}
						byte[] buf = new byte[8192];
						int n;
						while ((n = in.read(buf)) > 0) {
							z.write(buf, 0, n);
						}
					} finally {
						in.close();
					}
					z.closeEntry();
				}
			} finally {
				z.close();
			}
			info(parent, "Đã tạo báo cáo (không có mật khẩu proxy):\n" + out.getAbsolutePath(), "Xuất báo cáo lỗi");
		} catch (Throwable t) {
			info(parent, "Xuất báo cáo lỗi: " + t, "Xuất báo cáo lỗi");
		}
	}

	/** Thoát ngay, không chạy hook (để lần ghi cuối của chương trình không đè lên dữ liệu vừa nhập/khôi phục). */
	public static void exitNow() {
		Runtime.getRuntime().halt(0);
	}
}
