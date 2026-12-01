package org.microemu.app;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.microemu.log.Logger;

/**
 * Ghi dữ liệu người dùng an toàn (từ 1.4.0):
 *  - ghi nguyên tử (tệp tạm rồi đổi tên): mất điện giữa chừng thì tệp cũ vẫn còn;
 *  - mỗi lần mở chương trình, lần ghi ĐẦU TIÊN lên một tệp sẽ chép bản cũ vào backup/<ngày-giờ>/;
 *  - giữ tối đa KEEP thư mục sao lưu gần nhất;
 *  - dòng đầu "#che779 schema=N" cho biết phiên bản định dạng để lần sau chuyển đổi từ bản cũ.
 */
public final class DataStore {
	public static final int SCHEMA = 2;
	public static final String HEADER = "#che779 schema=" + SCHEMA;
	public static final int KEEP = 5;
	private static final String SESSION = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
	private static final Set<String> backedUp = new HashSet<String>();

	private DataStore() {
	}

	public static File backupRoot() {
		File d = Che779.dataDir();
		return d == null ? null : new File(d, "backup");
	}

	/** Dòng đầu có phải là tiêu đề định dạng hiện hành không (null/khác = bản cũ). */
	public static boolean isCurrent(String firstLine) {
		return firstLine != null && firstLine.trim().equals(HEADER);
	}

	/** Số schema ghi trong dòng đầu; 1 nếu không có tiêu đề (định dạng trước 1.4.0). */
	public static int schemaOf(String firstLine) {
		if (firstLine != null && firstLine.startsWith("#che779 schema=")) {
			try {
				return Integer.parseInt(firstLine.substring("#che779 schema=".length()).trim());
			} catch (NumberFormatException e) {
				return 1;
			}
		}
		return 1;
	}

	/** Ghi nguyên tử; lần ghi đầu tiên của phiên sẽ sao lưu bản cũ. */
	public static void writeAtomic(File f, String text) throws IOException {
		f.getParentFile().mkdirs();
		backupOnce(f);
		File tmp = new File(f.getPath() + ".tmp");
		Writer w = new OutputStreamWriter(new java.io.FileOutputStream(tmp), "UTF-8");
		try {
			w.write(text);
		} finally {
			w.close();
		}
		try {
			Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException ex) {
			Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** Sao lưu tệp (nếu đang tồn tại) một lần trong mỗi phiên chạy. */
	public static synchronized void backupOnce(File f) {
		try {
			if (f == null || !f.isFile() || !backedUp.add(f.getAbsolutePath())) {
				return;
			}
			File root = backupRoot();
			if (root == null) {
				return;
			}
			File dir = new File(root, SESSION);
			dir.mkdirs();
			Files.copy(f.toPath(), new File(dir, f.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
			prune(root);
		} catch (Throwable t) {
			Logger.debug("DataStore.backupOnce", t.toString());
		}
	}

	/** Danh sách thư mục sao lưu, mới nhất trước. */
	public static List<File> listBackups() {
		File root = backupRoot();
		List<File> r = new ArrayList<File>();
		File[] a = root == null ? null : root.listFiles();
		if (a != null) {
			for (File x : a) {
				if (x.isDirectory()) {
					r.add(x);
				}
			}
		}
		Collections.sort(r, new Comparator<File>() {
			public int compare(File a, File b) {
				return b.getName().compareTo(a.getName());
			}
		});
		return r;
	}

	static void prune(File root) {
		List<File> all = listBackups();
		for (int i = KEEP; i < all.size(); i++) {
			deleteTree(all.get(i));
		}
	}

	static void deleteTree(File f) {
		File[] k = f.listFiles();
		if (k != null) {
			for (File c : k) {
				deleteTree(c);
			}
		}
		f.delete();
	}

	/**
	 * Khôi phục các tệp trong một thư mục sao lưu về thư mục dữ liệu. Trạng thái hiện tại được chép trước vào
	 * backup/<ngày-giờ>-truoc-khoi-phuc để có thể quay lại. Trả về thông báo cho người dùng.
	 */
	public static String restore(File backupDir) {
		try {
			File data = Che779.dataDir();
			File[] files = backupDir.listFiles();
			if (data == null || files == null || files.length == 0) {
				return "Thư mục sao lưu trống.";
			}
			File safe = new File(backupRoot(), SESSION + "-truoc-khoi-phuc");
			safe.mkdirs();
			int n = 0;
			for (File f : files) {
				if (!f.isFile()) {
					continue;
				}
				File cur = new File(data, f.getName());
				if (cur.isFile()) {
					Files.copy(cur.toPath(), new File(safe, f.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
				}
				Files.copy(f.toPath(), cur.toPath(), StandardCopyOption.REPLACE_EXISTING);
				n++;
			}
			prune(backupRoot());
			return "Đã khôi phục " + n + " tệp từ " + backupDir.getName() + ". Hãy khởi động lại chương trình.";
		} catch (Throwable t) {
			return "Khôi phục lỗi: " + t;
		}
	}

	// ------------------------------------------------------------ chuyển thư mục Linux (một lần)
	private static boolean legacyChecked;

	/**
	 * Linux/Termux không có APPDATA: trước 1.4.0 V1 và V2 dùng chung ~/.che779. Từ 1.4.0 mỗi bản có thư mục riêng
	 * ~/.che779/<APP_DIR>. Lần đầu, CHÉP (không xóa) các tệp thuộc bản này từ ~/.che779 sang thư mục riêng.
	 */
	static synchronized void migrateLegacyLinux(File base, File target, boolean isV2) {
		if (legacyChecked) {
			return;
		}
		legacyChecked = true;
		try {
			// dấu hiệu đã chép: tránh chép lại, và vẫn chép được khi thư mục đích đã được script tạo sẵn
			File marker = new File(target, ".da-chep-tu-che779-cu");
			if (marker.exists()) {
				return;
			}
			List<String> names = new ArrayList<String>();
			String[] known = isV2
					? new String[] { "Che779V2.xml", "tabs.txt", "tab_proxies.txt", "proxies.txt", "Che779V2.log" }
					: new String[] { "che779.xml", "proxies.txt", "che779.log" };
			names.addAll(Arrays.asList(known));
			File[] kids = base.listFiles();
			if (kids == null) {
				return;
			}
			boolean any = false;
			for (File k : kids) {
				String n = k.getName();
				boolean mine = names.contains(n) && k.isFile();
				if (n.startsWith("suite-") && k.isDirectory()) {
					boolean tabSuite = n.contains("_tab");
					mine = isV2 == tabSuite;
				}
				if (n.equals("filesystem") && k.isDirectory()) {
					mine = true;
				}
				if (!mine) {
					continue;
				}
				target.mkdirs();
				copyTree(k, new File(target, n));
				any = true;
			}
			target.mkdirs();
			new FileOutputStream(marker).close();
			if (any) {
				Logger.debug("DataStore", "Đã chép dữ liệu cũ từ " + base + " sang " + target + " (bản cũ được giữ nguyên)");
			}
		} catch (Throwable t) {
			Logger.debug("DataStore.migrateLegacyLinux", t.toString());
		}
	}

	static void copyTree(File src, File dst) throws IOException {
		if (src.isDirectory()) {
			dst.mkdirs();
			File[] k = src.listFiles();
			if (k != null) {
				for (File c : k) {
					copyTree(c, new File(dst, c.getName()));
				}
			}
		} else {
			if (!dst.exists()) { // không đè tệp đã có ở thư mục mới
				Files.copy(src.toPath(), dst.toPath());
			}
		}
	}
}
