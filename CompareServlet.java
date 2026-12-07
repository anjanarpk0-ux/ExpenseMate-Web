import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.HashMap;

/**
 * Compare page: compares two months or two years of saved expenses.
 *
 * GET /compare?mode=month&a=2026-10&b=2026-09
 * GET /compare?mode=year&a=2026&b=2025
 *
 * Input (form) -> Process (this servlet reads MySQL and calculates) -> Display (tables)
 */
@WebServlet("/compare")
public class CompareServlet extends HttpServlet {

    // Totals for one period
    private static class Stats {
        int count = 0;
        double total = 0;
        double highest = 0;
        Map<String, Double> byCategory = new HashMap<String, Double>();

        void add(Expense e) {
            count++;
            total += e.getAmount();
            if (e.getAmount() > highest) {
                highest = e.getAmount();
            }
            String cat = (e.getCategory() == null || e.getCategory().trim().isEmpty())
                    ? "Not given" : e.getCategory().trim();
            Double old = byCategory.get(cat);
            byCategory.put(cat, (old == null ? 0 : old) + e.getAmount());
        }

        double average() {
            return count == 0 ? 0 : total / count;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // Read every expense from the MySQL database
        List<Expense> expenses;
        try {
            expenses = ExpenseDAO.findAll();
        } catch (SQLException e) {
            log("Failed to read expenses from MySQL.", e);
            out.println(Layout.top("Error", "compare", "result-page"));
            out.println("<div class='error-icon'>!</div>");
            out.println("<h1>Something went wrong</h1>");
            out.println("<p class='sub'>The expenses could not be read from the database.</p>");
            out.println(Layout.bottom());
            return;
        }

        // month or year
        String mode = "year".equals(request.getParameter("mode")) ? "year" : "month";
        int keyLength = mode.equals("year") ? 4 : 7;      // 2026  or  2026-10

        // All periods that really have expenses, newest first
        TreeSet<String> found = new TreeSet<String>(Collections.reverseOrder());
        for (Expense e : expenses) {
            String d = e.getDate();
            if (d != null && d.length() >= keyLength && Character.isDigit(d.charAt(0))) {
                found.add(d.substring(0, keyLength));
            }
        }
        List<String> periods = new ArrayList<String>(found);

        // Chosen periods (default: the newest two)
        String a = pick(request.getParameter("a"), periods, 0);
        String b = pick(request.getParameter("b"), periods, 1);

        out.println(Layout.top("Compare", "compare", "card"));
        // colours for the Change column (kept here so they work even if style.css is old)
        out.println("<style>"
                  + "td.up, span.up { color: #d93025; font-weight: 600; }"
                  + "td.down, span.down { color: #1a9d5c; font-weight: 600; }"
                  + "td.same, span.same { color: #6b6f80; }"
                  + "</style>");
        out.println("<h1>Compare Expenses</h1>");
        out.println("<p class='sub'>Compare two months or two years of your saved expenses.</p>");

        if (periods.isEmpty()) {
            out.println("<p class='sub'>No expenses added yet, so there is nothing to compare.</p>");
            out.println("<div class='button-area'><a href='expense.html' class='add-button'>+ Add Expense</a></div>");
            out.println(Layout.bottom());
            return;
        }

        // ----- the form (GET) -----
        out.println("<form action='compare' method='get' class='filter-bar'>");
        out.println("<label for='mode'>Compare by</label>");
        out.println("<select name='mode' id='mode' onchange='this.form.a.selectedIndex=0;this.form.b.selectedIndex=1;this.form.submit()'>");
        out.println("<option value='month'" + (mode.equals("month") ? " selected" : "") + ">Month</option>");
        out.println("<option value='year'" + (mode.equals("year") ? " selected" : "") + ">Year</option>");
        out.println("</select>");
        printPeriodSelect(out, "a", "Period 1", periods, a, mode);
        printPeriodSelect(out, "b", "Period 2", periods, b, mode);
        out.println("<button type='submit' class='apply-button'>Compare</button>");
        out.println("</form>");

        if (periods.size() < 2 || a == null || b == null) {
            out.println("<p class='sub'>You need expenses in at least two different "
                      + (mode.equals("year") ? "years" : "months")
                      + " to compare. Add expenses with different dates and come back.</p>");
            out.println("<div class='button-area'><a href='expense.html' class='add-button'>+ Add Expense</a></div>");
            out.println(Layout.bottom());
            return;
        }

        // ---------- PROCESS ----------
        Stats sa = new Stats();
        Stats sb = new Stats();
        for (Expense e : expenses) {
            String d = e.getDate();
            if (d == null || d.length() < keyLength) {
                continue;
            }
            String key = d.substring(0, keyLength);
            if (key.equals(a)) {
                sa.add(e);
            }
            if (key.equals(b)) {
                sb.add(e);
            }
        }
        String la = label(a, mode);
        String lb = label(b, mode);

        // ---------- DISPLAY ----------
        out.println("<h2>" + Layout.esc(la) + " compared with " + Layout.esc(lb) + "</h2>");
        out.println("<table>");
        out.println("<tr><th>Measure</th><th class='num'>" + Layout.esc(la) + "</th><th class='num'>"
                  + Layout.esc(lb) + "</th><th class='num'>Change</th></tr>");
        out.println("<tr><td>Number of expenses</td><td class='num'>" + sa.count
                  + "</td><td class='num'>" + sb.count + "</td>"
                  + "<td class='num'>" + countChange(sa.count, sb.count) + "</td></tr>");
        out.println(moneyRow("Total spent", sa.total, sb.total));
        out.println(moneyRow("Average expense", sa.average(), sb.average()));
        out.println(moneyRow("Highest expense", sa.highest, sb.highest));
        out.println("</table>");

        // categories that appear in either period, biggest combined spending first
        final Stats fa = sa;
        final Stats fb = sb;
        List<String> cats = new ArrayList<String>();
        for (String c : sa.byCategory.keySet()) {
            cats.add(c);
        }
        for (String c : sb.byCategory.keySet()) {
            if (!cats.contains(c)) {
                cats.add(c);
            }
        }
        Collections.sort(cats, new Comparator<String>() {
            @Override
            public int compare(String x, String y) {
                return Double.compare(get(fa, y) + get(fb, y), get(fa, x) + get(fb, x));
            }
        });

        out.println("<h2>Spending by category</h2>");
        if (cats.isEmpty()) {
            out.println("<p class='sub'>No expenses in these two periods.</p>");
        } else {
            out.println("<table>");
            out.println("<tr><th>Category</th><th class='num'>" + Layout.esc(la) + "</th><th class='num'>"
                      + Layout.esc(lb) + "</th><th class='num'>Change</th></tr>");
            for (String c : cats) {
                out.println(moneyRow(Layout.esc(c), get(sa, c), get(sb, c)));
            }
            out.println("</table>");
        }

        out.println("<p class='note'>Change = Period 1 minus Period 2. Red means you spent more in Period 1, "
                  + "green means you spent less.</p>");

        out.println("<div class='button-area'>");
        out.println("<a href='summary' class='cancel'>View Summary</a>");
        out.println("<a href='history' class='cancel'>View History</a>");
        out.println("<a href='expense.html' class='add-button'>+ Add Expense</a>");
        out.println("</div>");
        out.println(Layout.bottom());
    }

    // ---------- helpers ----------

    private static double get(Stats s, String category) {
        Double v = s.byCategory.get(category);
        return v == null ? 0 : v;
    }

    // The requested period if it exists, otherwise the one at 'fallbackIndex' (or null)
    private static String pick(String wanted, List<String> periods, int fallbackIndex) {
        if (wanted != null && periods.contains(wanted)) {
            return wanted;
        }
        return fallbackIndex < periods.size() ? periods.get(fallbackIndex) : null;
    }

    private static void printPeriodSelect(PrintWriter out, String name, String text,
                                          List<String> periods, String chosen, String mode) {
        out.println("<label for='" + name + "'>" + text + "</label>");
        out.println("<select name='" + name + "' id='" + name + "'>");
        for (String p : periods) {
            out.println("<option value='" + p + "'" + (p.equals(chosen) ? " selected" : "") + ">"
                      + Layout.esc(label(p, mode)) + "</option>");
        }
        out.println("</select>");
    }

    // 2026-10 -> October 2026 ; 2026 -> 2026
    private static String label(String key, String mode) {
        if (key == null) {
            return "";
        }
        if (mode.equals("year")) {
            return key;
        }
        try {
            YearMonth ym = YearMonth.parse(key);
            return ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + ym.getYear();
        } catch (Exception e) {
            return key;
        }
    }

    private static String moneyRow(String name, double a, double b) {
        double diff = a - b;
        String cls = diff > 0 ? "up" : (diff < 0 ? "down" : "same");
        String sign = diff > 0 ? "+" : (diff < 0 ? "-" : "");
        String pct = "";
        if (b > 0) {
            double p = diff / b * 100;
            pct = " (" + (p > 0 ? "+" : "") + String.format(Locale.US, "%.1f", p) + "%)";
        } else if (a > 0) {
            pct = " (new)";
        }
        return "<tr><td>" + name + "</td>"
             + "<td class='num'>" + Layout.money(a) + "</td>"
             + "<td class='num'>" + Layout.money(b) + "</td>"
             + "<td class='num " + cls + "'>" + sign + Layout.money(Math.abs(diff)) + pct + "</td></tr>";
    }

    private static String countChange(int a, int b) {
        int d = a - b;
        String cls = d > 0 ? "up" : (d < 0 ? "down" : "same");
        return "<span class='" + cls + "'>" + (d > 0 ? "+" : "") + d + "</span>";
    }
}