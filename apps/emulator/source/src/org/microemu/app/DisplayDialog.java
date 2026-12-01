package org.microemu.app;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

/**
 * Hộp thoại "Hiển thị" (từ 1.4.0): mức phóng của cửa sổ Scaled display, nội suy khi phóng,
 * luôn trên cùng, toàn màn hình. Chỉ có những mục thực sự tác động tới chương trình.
 */
final class DisplayDialog extends JDialog {
	private final Main main;
	private final JRadioButton[] zoom = new JRadioButton[4];
	private final JRadioButton[] interp = new JRadioButton[2];
	private final javax.swing.JCheckBox onTop = new javax.swing.JCheckBox("Luôn nằm trên cùng");
	private final javax.swing.JCheckBox full = new javax.swing.JCheckBox("Toàn màn hình (F11)");

	DisplayDialog(final Main m) {
		super(m, "Options · Hiển thị", true);
		this.main = m;
		JPanel body = new JPanel(new GridLayout(0, 1, 0, 6));
		body.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));

		body.add(new JLabel("Cách phóng hình (cửa sổ phóng riêng, số nguyên nên không bị nhòe):"));
		JPanel zp = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		ButtonGroup zg = new ButtonGroup();
		for (int i = 0; i < zoom.length; i++) {
			zoom[i] = new JRadioButton(i == 0 ? "x1 (tắt)" : "x" + (i + 1));
			zg.add(zoom[i]);
			zp.add(zoom[i]);
		}
		body.add(zp);

		body.add(new JLabel("Nội suy khi phóng:"));
		JPanel ip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		ButtonGroup ig = new ButtonGroup();
		String[] in = { "Gần nhất (sắc nét, như cũ)", "Mượt (bilinear, dễ mờ)" };
		for (int i = 0; i < interp.length; i++) {
			interp[i] = new JRadioButton(in[i]);
			ig.add(interp[i]);
			ip.add(interp[i]);
		}
		body.add(ip);
		body.add(onTop);
		body.add(full);
		body.add(new JLabel("Phím tắt: F11 toàn màn hình, F12 Sleep, Ctrl+Q thoát."));
		add(body, BorderLayout.CENTER);

		JPanel btn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
		JButton reset = new JButton("Khôi phục mặc định");
		JButton cancel = new JButton("Hủy");
		JButton apply = new JButton("Áp dụng");
		btn.add(reset);
		btn.add(cancel);
		btn.add(apply);
		add(btn, BorderLayout.SOUTH);

		load(m.currentZoom(), Che779.getInterp(), Che779.getOnTop() == 1, false);
		full.setSelected(m.isUndecorated());
		reset.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				load(1, 0, false, false);
			}
		});
		cancel.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				dispose();
			}
		});
		apply.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Che779.setInterp(interp[1].isSelected() ? 1 : 0);
				main.setOnTop(onTop.isSelected());
				int z = 1;
				for (int i = 0; i < zoom.length; i++) {
					if (zoom[i].isSelected()) {
						z = i + 1;
					}
				}
				main.applyZoom(z);
				main.setFullscreen(full.isSelected());
				dispose();
			}
		});
		getRootPane().setDefaultButton(apply);
		pack();
		setLocationRelativeTo(m);
	}

	private void load(int z, int ip, boolean top, boolean fs) {
		zoom[Math.max(1, Math.min(4, z)) - 1].setSelected(true);
		interp[ip == 1 ? 1 : 0].setSelected(true);
		onTop.setSelected(top);
		full.setSelected(fs);
	}
}
