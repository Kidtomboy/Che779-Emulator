using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Windows.Forms;

namespace Che779.Remoter
{
    /// <summary>
    /// Bố cục giao diện (từ 1.4.0): Cổ điển (như 1.3.1) và Mới (thanh điều hướng trái, trang Cửa sổ / Cài đặt,
    /// thanh tìm kiếm, trung tâm sự kiện). Hai bố cục dùng chung các thẻ và điều khiển nên mọi chức năng giống nhau.
    /// </summary>
    internal partial class MainForm
    {
        private Control rootHost;
        private Control pageWin, pageSet;
        private Button navWin, navSet;
        private int navPage;
        private TextBox txtSearch;
        private ListBox lstEvents;
        private ToolStripMenuItem miLayNew, miLayOld;

        // =====================================================================  thẻ 7: trung tâm sự kiện
        private CardPanel BuildCard7()
        {
            CardPanel card = MakeCard(7, "Trung tâm sự kiện");
            lstEvents = new ListBox();
            lstEvents.Dock = DockStyle.Fill;
            lstEvents.BorderStyle = BorderStyle.None;
            lstEvents.IntegralHeight = false;
            lstEvents.SelectionMode = SelectionMode.None;
            card.Controls.Add(lstEvents);
            return card;
        }

        /// <summary>Ghi một sự kiện (gọi được từ mọi luồng). Giữ tối đa 60 dòng, mới nhất ở trên.</summary>
        internal void LogEvent(string text)
        {
            if (lstEvents == null || IsDisposed) return;
            if (InvokeRequired)
            {
                try { BeginInvoke(new Action<string>(LogEvent), text); } catch (Exception) { }
                return;
            }
            lstEvents.Items.Insert(0, DateTime.Now.ToString("HH:mm:ss") + "  " + text);
            while (lstEvents.Items.Count > 60) lstEvents.Items.RemoveAt(lstEvents.Items.Count - 1);
        }

        // =====================================================================  áp dụng bố cục
        private void ApplyLayout()
        {
            SuspendLayout();
            Control old = rootHost;
            if (old != null) Controls.Remove(old);
            // gỡ các thẻ khỏi vùng chứa cũ để chúng không bị hủy theo vùng chứa
            foreach (CardPanel c in cards)
            {
                if (c.Parent != null) c.Parent.Controls.Remove(c);
            }
            rootHost = layoutMode == 1 ? BuildRootNew() : BuildRootClassic();
            Controls.Add(rootHost);
            Controls.SetChildIndex(rootHost, 0); // ra trước để thanh menu được dock trước
            if (old != null) old.Dispose();
            ResumeLayout(true);
            if (theme != null) ApplyTheme();
        }

        private Control BuildSideColumn()
        {
            TableLayoutPanel side = new TableLayoutPanel();
            side.Dock = DockStyle.Fill;
            side.ColumnCount = 1;
            side.RowCount = 2;
            side.Margin = new Padding(0);
            side.RowStyles.Add(new RowStyle(SizeType.Absolute, 340f));
            side.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
            side.Controls.Add(card5, 0, 0);
            side.Controls.Add(card6, 0, 1);
            return side;
        }

        // ---------------- bố cục Cổ điển (giữ nguyên như 1.3.1)
        private Control BuildRootClassic()
        {
            txtSearch = null;
            TableLayoutPanel root = new TableLayoutPanel();
            root.Dock = DockStyle.Fill;
            root.ColumnCount = 2;
            root.RowCount = 1;
            root.Padding = new Padding(14, 14, 14, 4);
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f));
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 316f));

            TableLayoutPanel main = new TableLayoutPanel();
            main.Dock = DockStyle.Fill;
            main.ColumnCount = 1;
            main.RowCount = 4;
            main.Margin = new Padding(0, 0, 12, 0);
            main.RowStyles.Add(new RowStyle(SizeType.Absolute, 168f));
            main.RowStyles.Add(new RowStyle(SizeType.Absolute, 172f));
            main.RowStyles.Add(new RowStyle(SizeType.Absolute, 158f));
            main.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
            main.Controls.Add(card1, 0, 0);
            main.Controls.Add(card2, 0, 1);
            main.Controls.Add(card3, 0, 2);
            main.Controls.Add(card4, 0, 3);
            root.Controls.Add(main, 0, 0);
            root.Controls.Add(BuildSideColumn(), 1, 0);
            return root;
        }

        // ---------------- bố cục Mới
        private Control BuildRootNew()
        {
            TableLayoutPanel root = new TableLayoutPanel();
            root.Dock = DockStyle.Fill;
            root.ColumnCount = 3;
            root.RowCount = 1;
            root.Padding = new Padding(10, 14, 14, 4);
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 168f));
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f));
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 316f));

            root.Controls.Add(BuildNav(), 0, 0);

            Panel content = new Panel();
            content.Dock = DockStyle.Fill;
            content.Margin = new Padding(0, 0, 12, 0);
            pageWin = BuildPageWin();
            pageSet = BuildPageSet();
            content.Controls.Add(pageWin);
            content.Controls.Add(pageSet);
            root.Controls.Add(content, 1, 0);
            root.Controls.Add(BuildSideColumn(), 2, 0);
            ShowPage(navPage);
            return root;
        }

        private Button MakeNavButton(string text, int page)
        {
            Button b = MakeButton(text, null, 150);
            b.Dock = DockStyle.Top;
            b.Height = 40;
            b.TextAlign = ContentAlignment.MiddleLeft;
            b.Margin = new Padding(0, 0, 0, 6);
            int p = page;
            b.Click += delegate { ShowPage(p); };
            return b;
        }

        private Control BuildNav()
        {
            Panel nav = new Panel();
            nav.Dock = DockStyle.Fill;
            nav.Margin = new Padding(0, 0, 12, 0);

            // thêm theo thứ tự ngược vì Dock = Top xếp từ trên xuống theo thứ tự thêm ngược lại
            Button ver = MakeButton("ℹ️  Phiên bản", OnShowVersions, 150);
            ver.Dock = DockStyle.Bottom;
            ver.Height = 34;
            ver.Margin = new Padding(0);
            Panel themeRow = new Panel();
            themeRow.Dock = DockStyle.Bottom;
            themeRow.Height = 42;
            Button dark = MakeButton("Tối", delegate { chkDark.Checked = true; }, 70);
            dark.Location = new Point(0, 4);
            dark.Height = 32;
            Button light = MakeButton("Sáng", delegate { chkDark.Checked = false; }, 70);
            light.Location = new Point(78, 4);
            light.Height = 32;
            themeRow.Controls.Add(dark);
            themeRow.Controls.Add(light);
            Label lt = MakeLabel("Giao diện");
            lt.Tag = "muted";
            lt.Dock = DockStyle.Bottom;
            lt.Margin = new Padding(0);

            navSet = MakeNavButton("⚙️  Cài đặt", 1);
            navWin = MakeNavButton("🪟  Cửa sổ", 0);
            nav.Controls.Add(navSet);
            nav.Controls.Add(navWin);
            nav.Controls.Add(ver);
            nav.Controls.Add(themeRow);
            nav.Controls.Add(lt);
            return nav;
        }

        private Control BuildPageWin()
        {
            TableLayoutPanel p = new TableLayoutPanel();
            p.Dock = DockStyle.Fill;
            p.ColumnCount = 1;
            p.RowCount = 4;
            p.RowStyles.Add(new RowStyle(SizeType.Absolute, 48f));
            p.RowStyles.Add(new RowStyle(SizeType.Absolute, 158f));
            p.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
            p.RowStyles.Add(new RowStyle(SizeType.Absolute, 120f));

            FlowLayoutPanel tb = new FlowLayoutPanel();
            tb.Dock = DockStyle.Fill;
            tb.WrapContents = false;
            tb.Margin = new Padding(0, 0, 0, 6);
            Label find = MakeLabel("Tìm tab");
            txtSearch = new TextBox();
            txtSearch.Width = 220;
            txtSearch.BorderStyle = BorderStyle.FixedSingle;
            txtSearch.Margin = new Padding(0, 8, 14, 0);
            txtSearch.TextChanged += delegate { ApplySearch(); };
            Button start = MakeButton("▶️  Bắt đầu", OnStart, 110);
            primaryButtons.Add(start);
            tb.Controls.Add(find);
            tb.Controls.Add(txtSearch);
            tb.Controls.Add(start);
            tb.Controls.Add(MakeButton("🎮  Thêm game...", OnAddGame, 130));
            tb.Controls.Add(MakeButton("➕  Thêm N tab", OnAddN, 120));
            tb.Controls.Add(MakeButton("🧩  Xếp tự động", OnArrange, 120));

            p.Controls.Add(tb, 0, 0);
            p.Controls.Add(card3, 0, 1);
            p.Controls.Add(card4, 0, 2);
            p.Controls.Add(card7, 0, 3);
            return p;
        }

        private Control BuildPageSet()
        {
            TableLayoutPanel p = new TableLayoutPanel();
            p.Dock = DockStyle.Fill;
            p.ColumnCount = 1;
            p.RowCount = 3;
            p.RowStyles.Add(new RowStyle(SizeType.Absolute, 168f));
            p.RowStyles.Add(new RowStyle(SizeType.Absolute, 172f));
            p.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
            p.Controls.Add(card1, 0, 0);
            p.Controls.Add(card2, 0, 1);
            return p;
        }

        private void ShowPage(int page)
        {
            navPage = page == 1 ? 1 : 0;
            if (pageWin != null) pageWin.Visible = navPage == 0;
            if (pageSet != null) pageSet.Visible = navPage == 1;
            UpdateNavStyle();
        }

        /// <summary>Nút điều hướng đang chọn được tô màu nhấn.</summary>
        private void UpdateNavStyle()
        {
            if (theme == null || layoutMode != 1) return;
            Button[] bs = new Button[] { navWin, navSet };
            for (int i = 0; i < bs.Length; i++)
            {
                if (bs[i] == null || bs[i].IsDisposed) continue;
                bool on = i == navPage;
                bs[i].BackColor = on ? theme.Accent : theme.Field;
                bs[i].ForeColor = on ? theme.AccentText : theme.Text;
                bs[i].FlatAppearance.BorderColor = on ? theme.Accent : theme.Border;
            }
        }

        private void SetLayout(int mode)
        {
            int m = mode == 0 ? 0 : 1;
            if (m == layoutMode) return;
            layoutMode = m;
            ApplyLayout();
            cfg.SetInt("layout", layoutMode);
        }

        // =====================================================================  tìm kiếm trong bảng tab
        private void ApplySearch()
        {
            string q = txtSearch == null ? "" : txtSearch.Text.Trim().ToLowerInvariant();
            foreach (DataGridViewRow row in grid.Rows)
            {
                EmuTab t = row.Tag as EmuTab;
                if (t == null) continue;
                bool show = q.Length == 0;
                if (!show)
                {
                    string hay = ("tab " + t.Index + " " + (t.GamePath == null ? "" : Path.GetFileName(t.GamePath))
                        + " " + t.Note + " " + t.Group + " " + t.Status).ToLowerInvariant();
                    show = hay.Contains(q);
                }
                if (row.Visible == show) continue;
                try
                {
                    if (!show && grid.CurrentRow == row) grid.CurrentCell = null; // hàng đang chọn không ẩn được
                    row.Visible = show;
                }
                catch (Exception) { }
            }
        }

        // =====================================================================  chip trạng thái và màu nhóm
        private void OnGridFormatting(object sender, DataGridViewCellFormattingEventArgs e)
        {
            if (e.RowIndex < 0 || theme == null || e.RowIndex >= grid.Rows.Count) return;
            EmuTab t = grid.Rows[e.RowIndex].Tag as EmuTab;
            if (t == null) return;
            bool dark = chkDark != null && chkDark.Checked;
            if (e.ColumnIndex == 3)
            {
                string st = t.Status ?? "";
                Color c = theme.Muted;
                if (t.Running && t.Sleeping) c = dark ? Color.FromArgb(0x6C, 0xB6, 0xFF) : Color.FromArgb(0x1F, 0x6F, 0xC9);
                else if (t.Running && t.Hidden) c = theme.Muted;
                else if (t.Running) c = dark ? Color.FromArgb(0x4A, 0xDE, 0x80) : Color.FromArgb(0x1E, 0x8E, 0x4E);
                else if (st.StartsWith("Lỗi") || st.StartsWith("Thiếu")) c = theme.Danger;
                else if (st.StartsWith("Mở lại") || st.StartsWith("Đang")) c = dark ? Color.FromArgb(0xF5, 0xC2, 0x4B) : Color.FromArgb(0xB7, 0x79, 0x0A);
                e.CellStyle.ForeColor = c;
                e.CellStyle.Font = new Font(grid.Font, FontStyle.Bold);
            }
            else if (e.ColumnIndex == 10 && !string.IsNullOrEmpty(t.Group))
            {
                e.CellStyle.ForeColor = GroupColor(t.Group, dark);
                e.CellStyle.Font = new Font(grid.Font, FontStyle.Bold);
            }
        }

        /// <summary>Màu ổn định theo tên nhóm (cùng tên → cùng màu).</summary>
        private static Color GroupColor(string group, bool dark)
        {
            Color[] pal = dark
                ? new Color[] { Color.FromArgb(0xFF, 0x7B, 0x7B), Color.FromArgb(0x4A, 0xDE, 0x80), Color.FromArgb(0x6C, 0xB6, 0xFF),
                    Color.FromArgb(0xF5, 0xC2, 0x4B), Color.FromArgb(0xC0, 0x8B, 0xFF), Color.FromArgb(0xFF, 0x9F, 0x5A) }
                : new Color[] { Color.FromArgb(0xC6, 0x28, 0x28), Color.FromArgb(0x1E, 0x8E, 0x4E), Color.FromArgb(0x1F, 0x6F, 0xC9),
                    Color.FromArgb(0xB7, 0x79, 0x0A), Color.FromArgb(0x7B, 0x3F, 0xC4), Color.FromArgb(0xD0, 0x6A, 0x18) };
            int h = 17;
            foreach (char ch in group.ToLowerInvariant()) h = h * 31 + ch;
            return pal[(h & 0x7FFFFFFF) % pal.Length];
        }
    }
}
