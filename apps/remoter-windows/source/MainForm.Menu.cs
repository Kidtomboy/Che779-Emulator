using System;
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
            view.DropDownOpening += delegate { miDark.Checked = chkDark.Checked; miTop.Checked = chkTop.Checked; };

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
            if (e.ColumnIndex != 9 || e.RowIndex < 0) return;
            EmuTab t = grid.Rows[e.RowIndex].Tag as EmuTab;
            if (t == null) return;
            object v = grid.Rows[e.RowIndex].Cells[9].Value;
            t.Note = v == null ? "" : v.ToString();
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
