using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Windows.Forms;

namespace Che779.Remoter
{
    /// <summary>Thanh menu (từ 1.4.0): Tệp, Xem, Trợ giúp, và ghi chú theo tab. Dùng lại các hàm xử lý có sẵn.</summary>
    internal partial class MainForm
    {
        private MenuStrip menuBar;
        private ToolStripMenuItem miDark, miTop;

        private void BuildMenu()
        {
            menuBar = new MenuStrip();
            menuBar.Dock = DockStyle.Top;

            ToolStripMenuItem file = new ToolStripMenuItem("Tệp");
            file.DropDownItems.Add(new ToolStripMenuItem("Lưu hồ sơ...", null, OnSaveProfile));
            file.DropDownItems.Add(new ToolStripMenuItem("Nạp hồ sơ...", null, OnLoadProfile));
            file.DropDownItems.Add(new ToolStripSeparator());
            file.DropDownItems.Add(new ToolStripMenuItem("Khôi phục cấu hình từ sao lưu...", null, OnRestoreBackup));
            file.DropDownItems.Add(new ToolStripMenuItem("Mở thư mục dữ liệu", null, OnOpenDataDir));
            file.DropDownItems.Add(new ToolStripSeparator());
            file.DropDownItems.Add(new ToolStripMenuItem("Thoát", null, delegate { Close(); }));

            ToolStripMenuItem view = new ToolStripMenuItem("Xem");
            miDark = new ToolStripMenuItem("Giao diện tối");
            miDark.Click += delegate { chkDark.Checked = !chkDark.Checked; };
            miTop = new ToolStripMenuItem("Luôn nằm trên cùng");
            miTop.Click += delegate { chkTop.Checked = !chkTop.Checked; };
            view.DropDownItems.Add(miDark);
            view.DropDownItems.Add(miTop);
            view.DropDownItems.Add(new ToolStripSeparator());
            miLayNew = new ToolStripMenuItem("Bố cục Mới (thanh điều hướng trái)");
            miLayNew.Click += delegate { SetLayout(1); };
            miLayOld = new ToolStripMenuItem("Bố cục Cổ điển");
            miLayOld.Click += delegate { SetLayout(0); };
            view.DropDownItems.Add(miLayNew);
            view.DropDownItems.Add(miLayOld);
            view.DropDownItems.Add(new ToolStripSeparator());
            view.DropDownItems.Add(new ToolStripMenuItem("Tích chọn theo nhóm...", null, OnSelectGroup));
            view.DropDownOpening += delegate
            {
                miDark.Checked = chkDark.Checked; miTop.Checked = chkTop.Checked;
                miLayNew.Checked = layoutMode == 1; miLayOld.Checked = layoutMode == 0;
            };

            ToolStripMenuItem help = new ToolStripMenuItem("Trợ giúp");
            help.DropDownItems.Add(new ToolStripMenuItem("Phiên bản...", null, OnShowVersions));
            help.DropDownItems.Add(new ToolStripMenuItem("Mở thư mục dữ liệu", null, OnOpenDataDir));

            menuBar.Items.Add(file);
            menuBar.Items.Add(view);
            menuBar.Items.Add(help);
            MainMenuStrip = menuBar;
            Controls.Add(menuBar);
        }

        /// <summary>Chọn một bản cấu hình đã sao lưu (backup\yyyyMMdd-HHmmss\che779_remoter.ini) và nạp lại.</summary>
        private void OnRestoreBackup(object s, EventArgs e)
        {
            if (RunningOf(tabs).Count > 0)
            {
                MessageBox.Show(this, "Hãy dừng các tab đang chạy trước khi khôi phục.", AppTitle);
                return;
            }
            if (Settings.ListBackups().Count == 0)
            {
                MessageBox.Show(this, "Chưa có bản sao lưu cấu hình nào (tạo ở lần lưu đầu tiên mỗi phiên).", AppTitle);
                return;
            }
            OpenFileDialog dlg = new OpenFileDialog();
            dlg.Title = "Chọn bản sao lưu cấu hình";
            dlg.InitialDirectory = Settings.BackupDir;
            dlg.Filter = "Cấu hình Remoter (*.ini)|*.ini";
            if (dlg.ShowDialog(this) != DialogResult.OK) return;
            cfg.Clear();
            cfg.LoadFrom(dlg.FileName);
            tabs.Clear();
            grid.Rows.Clear();
            LoadSettingsToUi();
            ApplyTheme();
        }

        // ---- ghi chú theo tab
        private void OnNoteEdited(object sender, DataGridViewCellEventArgs e)
        {
            if ((e.ColumnIndex != 9 && e.ColumnIndex != 10) || e.RowIndex < 0) return;
            EmuTab t = grid.Rows[e.RowIndex].Tag as EmuTab;
            if (t == null) return;
            object v = grid.Rows[e.RowIndex].Cells[e.ColumnIndex].Value;
            string text = v == null ? "" : v.ToString();
            if (e.ColumnIndex == 9) t.Note = text; else t.Group = text.Trim();
        }

        private void SetGroup(EmuTab t, string group)
        {
            t.Group = group ?? "";
            foreach (DataGridViewRow row in grid.Rows)
            {
                if (row.Tag == t) { row.Cells[10].Value = t.Group; break; }
            }
        }

        /// <summary>Tích chọn các tab thuộc một nhóm (bỏ chọn các tab còn lại).</summary>
        private void OnSelectGroup(object s, EventArgs e)
        {
            List<string> groups = new List<string>();
            foreach (EmuTab t in tabs)
            {
                if (!string.IsNullOrEmpty(t.Group) && !groups.Contains(t.Group)) groups.Add(t.Group);
            }
            if (groups.Count == 0)
            {
                MessageBox.Show(this, "Chưa có nhóm nào. Gõ tên nhóm vào cột \"Nhóm\" của từng tab trước.", AppTitle);
                return;
            }
            Form f = new Form();
            f.Text = "Chọn nhóm";
            f.FormBorderStyle = FormBorderStyle.FixedDialog;
            f.StartPosition = FormStartPosition.CenterParent;
            f.MaximizeBox = false;
            f.MinimizeBox = false;
            f.ClientSize = new System.Drawing.Size(280, 90);
            ComboBox cb = new ComboBox();
            cb.DropDownStyle = ComboBoxStyle.DropDownList;
            cb.Items.AddRange(groups.ToArray());
            cb.SelectedIndex = 0;
            cb.SetBounds(12, 12, 256, 24);
            Button ok = new Button();
            ok.Text = "Chọn";
            ok.DialogResult = DialogResult.OK;
            ok.SetBounds(188, 50, 80, 28);
            f.Controls.Add(cb);
            f.Controls.Add(ok);
            f.AcceptButton = ok;
            if (f.ShowDialog(this) != DialogResult.OK) return;
            string g = cb.SelectedItem.ToString();
            foreach (DataGridViewRow row in grid.Rows)
            {
                EmuTab t = row.Tag as EmuTab;
                if (t != null) row.Cells[0].Value = (t.Group == g);
            }
        }

        private void SetNote(EmuTab t, string note)
        {
            t.Note = note ?? "";
            foreach (DataGridViewRow row in grid.Rows)
            {
                if (row.Tag == t) { row.Cells[9].Value = t.Note; break; }
            }
        }
    }
}
