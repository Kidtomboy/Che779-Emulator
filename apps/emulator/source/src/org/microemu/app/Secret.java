package org.microemu.app;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.EnumSet;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Mã hóa mật khẩu proxy trước khi ghi ra đĩa (từ 1.4.0).
 *
 * Hai kiểu:
 *  - "enc1:"  khóa cục bộ: khóa ngẫu nhiên 256 bit nằm trong tệp ".key" ở thư mục dữ liệu (chỉ chủ tài khoản đọc được).
 *             Chống xem lén / lộ khi gửi nhầm tệp proxies.txt. KHÔNG chống được người đã có cả tệp dữ liệu lẫn tệp .key.
 *  - "encp1:" khóa suy ra từ cụm mật khẩu (PBKDF2): dùng khi xuất/nhập bộ dữ liệu sang máy khác.
 * Giá trị không có tiền tố được coi là mật khẩu cũ (bản trước 1.4.0) và trả về nguyên văn để tự chuyển đổi.
 */
public final class Secret {
	private static final String P_LOCAL = "enc1:";
	private static final String P_PASS = "encp1:";
	private static final Charset UTF8 = Charset.forName("UTF-8");
	private static final SecureRandom RNG = new SecureRandom();
	private static byte[] localKey;

	private Secret() {
	}

	private static synchronized byte[] localKey() throws IOException {
		if (localKey != null) {
			return localKey;
		}
		File dir = Che779.dataDir();
		if (dir == null) {
			throw new IOException("không có thư mục dữ liệu");
		}
		dir.mkdirs();
		File f = new File(dir, ".key");
		if (f.exists() && f.length() == 32) {
			byte[] k = new byte[32];
			FileInputStream in = new FileInputStream(f);
			try {
				int n = 0;
				while (n < 32) {
					int r = in.read(k, n, 32 - n);
					if (r < 0) {
						break;
					}
					n += r;
				}
				if (n == 32) {
					localKey = k;
					return k;
				}
			} finally {
				in.close();
			}
		}
		byte[] k = new byte[32];
		RNG.nextBytes(k);
		FileOutputStream out = new FileOutputStream(f);
		try {
			out.write(k);
		} finally {
			out.close();
		}
		limitPermissions(f);
		localKey = k;
		return k;
	}

	/** Chỉ cho chủ tài khoản đọc/ghi (POSIX); trên Windows dùng cờ chủ sở hữu của Java. */
	private static void limitPermissions(File f) {
		try {
			Files.setPosixFilePermissions(f.toPath(),
					EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
		} catch (Throwable t) {
			f.setReadable(false, false);
			f.setReadable(true, true);
			f.setWritable(false, false);
			f.setWritable(true, true);
		}
	}

	private static byte[] seal(byte[] key, byte[] plain, byte[] saltOrNull) throws Exception {
		byte[] iv = new byte[12];
		RNG.nextBytes(iv);
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
		byte[] ct = c.doFinal(plain);
		int sl = saltOrNull == null ? 0 : saltOrNull.length;
		byte[] out = new byte[sl + iv.length + ct.length];
		if (sl > 0) {
			System.arraycopy(saltOrNull, 0, out, 0, sl);
		}
		System.arraycopy(iv, 0, out, sl, iv.length);
		System.arraycopy(ct, 0, out, sl + iv.length, ct.length);
		return out;
	}

	private static byte[] open(byte[] key, byte[] blob, int off) throws Exception {
		byte[] iv = Arrays.copyOfRange(blob, off, off + 12);
		byte[] ct = Arrays.copyOfRange(blob, off + 12, blob.length);
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
		return c.doFinal(ct);
	}

	private static byte[] derive(char[] pass, byte[] salt) throws Exception {
		PBEKeySpec spec = new PBEKeySpec(pass, salt, 150000, 256);
		return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
	}

	public static boolean isEncrypted(String s) {
		return s != null && (s.startsWith(P_LOCAL) || s.startsWith(P_PASS));
	}

	/** Mã hóa bằng khóa cục bộ. Chuỗi rỗng giữ rỗng. Lỗi mã hóa: trả về "" (không bao giờ ghi mật khẩu thô). */
	public static String enc(String plain) {
		if (plain == null || plain.length() == 0) {
			return "";
		}
		try {
			byte[] b = seal(localKey(), plain.getBytes(UTF8), null);
			return P_LOCAL + Base64.getEncoder().encodeToString(b);
		} catch (Throwable t) {
			return "";
		}
	}

	/** Giải mã khóa cục bộ. Không có tiền tố: coi là mật khẩu cũ chưa mã hóa. Giải mã lỗi: "". */
	public static String dec(String s) {
		if (s == null || s.length() == 0) {
			return "";
		}
		if (!s.startsWith(P_LOCAL)) {
			return s.startsWith(P_PASS) ? "" : s;
		}
		try {
			byte[] blob = Base64.getDecoder().decode(s.substring(P_LOCAL.length()));
			return new String(open(localKey(), blob, 0), UTF8);
		} catch (Throwable t) {
			return "";
		}
	}

	/** Mã hóa bằng cụm mật khẩu (dùng khi xuất ra tệp .zip). */
	public static String encWithPass(String plain, char[] pass) {
		if (plain == null || plain.length() == 0) {
			return "";
		}
		try {
			byte[] salt = new byte[16];
			RNG.nextBytes(salt);
			byte[] b = seal(derive(pass, salt), plain.getBytes(UTF8), salt);
			return P_PASS + Base64.getEncoder().encodeToString(b);
		} catch (Throwable t) {
			return "";
		}
	}

	/** Giải mã bằng cụm mật khẩu; sai cụm hoặc hỏng dữ liệu trả về null. */
	public static String decWithPass(String s, char[] pass) {
		if (s == null || s.length() == 0) {
			return "";
		}
		if (!s.startsWith(P_PASS)) {
			return s.startsWith(P_LOCAL) ? null : s;
		}
		try {
			byte[] blob = Base64.getDecoder().decode(s.substring(P_PASS.length()));
			byte[] salt = Arrays.copyOfRange(blob, 0, 16);
			return new String(open(derive(pass, salt), blob, 16), UTF8);
		} catch (Throwable t) {
			return null;
		}
	}
}
