import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Phase 4: reads the saved expenses, calculates the totals
 * (count, total, average, highest, spending by category and by
 * payment method) and shows them on one summary page.
 *
 * Input (expense.html) -> Process (this servlet) -> Display (summary page)
 */
@WebServlet("/summary")
public class SummaryServlet extends HttpServlet {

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
            out.println(Layout.top("Error", "summary", "result-page"));
            out.println("<div class='error-icon'>!</div>");
            out.println("<h1>Something went wrong</h1>");
            out.println("<p class='sub'>The expenses could not be read from the database.</p>");
            out.println(Layout.bottom());
            return;
        }

        out.println(Layout.top("Summary", "summary", "card"));
        out.println("<h1>Expense Summary</h1>");

        if (expenses.isEmpty()) {
            out.println("<p class='sub'>No expenses added yet, so there is nothing to summarise.</p>");
            out.println("<div class='button-area'>");
            out.println("<a href='expense.html' class='add-button'>+ Add Expense</a>");
            out.println("</div>");
            out.println(Layout.bottom());
            return;
        }

        out.println("<p class='sub'>Calculated from the expenses saved in the database.</p>");

        // ---------- PROCESS ----------
        int count = expenses.size();
        double total = 0;
        Expense highest = expenses.get(0);

        // key = category (or payment method), value = { entries, amount }
        Map<String, double[]> byCategory = new HashMap<String, double[]>();
        Map<String, double[]> byPayment = new HashMap<String, double[]>();

        for (Expense e : expenses) {
            total += e.getAmount();
            if (e.getAmount() > highest.getAmount()) {
                highest = e;
            }
            addTo(byCategory, e.getCategory(), e.getAmount());
            addTo(byPayment, e.getPaymentMethod(), e.getAmount());
        }
        double average = total / count;

        // ---------- DISPLAY ----------
        out.println("<div class='stat-grid'>");
        out.println("<div class='stat'><span>Number of expenses</span><strong>"
                  + count + "</strong></div>");
        out.println("<div class='stat'><span>Total spent</span><strong>"
                  + Layout.money(total) + "</strong></div>");
        out.println("<div class='stat'><span>Average expense</span><strong>"
                  + Layout.money(average) + "</strong></div>");
        out.println("<div class='stat'><span>Highest expense</span><strong>"
                  + Layout.money(highest.getAmount()) + "</strong><small>"
                  + Layout.esc(highest.getExpenseName()) + "</small></div>");
        out.println("</div>");

        printBreakdown(out, "Spending by category", "Category", byCategory, total);
        printBreakdown(out, "Spending by payment method", "Payment method", byPayment, total);

        out.println("<div class='button-area'>");
        out.println("<a href='history' class='cancel'>View History</a>");
        out.println("<a href='expense.html' class='add-button'>+ Add Expense</a>");
        out.println("</div>");
        out.println(Layout.bottom());
    }

    // Add one expense to a group: slot[0] = how many, slot[1] = total amount
    private void addTo(Map<String, double[]> map, String key, double amount) {
        String name = (key == null || key.trim().isEmpty()) ? "Not given" : key.trim();
        double[] slot = map.get(name);
        if (slot == null) {
            slot = new double[2];
            map.put(name, slot);
        }
        slot[0] += 1;
        slot[1] += amount;
    }

    // Print one table, biggest spending first, with a bar for each share
    private void printBreakdown(PrintWriter out, String title, String firstColumn,
                                Map<String, double[]> data, double total) {

        List<Map.Entry<String, double[]>> rows =
                new ArrayList<Map.Entry<String, double[]>>(data.entrySet());
        Collections.sort(rows, new Comparator<Map.Entry<String, double[]>>() {
            @Override
            public int compare(Map.Entry<String, double[]> a, Map.Entry<String, double[]> b) {
                return Double.compare(b.getValue()[1], a.getValue()[1]);
            }
        });

        out.println("<h2>" + title + "</h2>");
        out.println("<table>");
        out.println("<tr><th>" + firstColumn + "</th><th class='num'>Entries</th>"
                  + "<th class='num'>Total</th><th>Share of spending</th></tr>");

        for (Map.Entry<String, double[]> row : rows) {
            double[] slot = row.getValue();
            double share = (total > 0) ? slot[1] / total * 100 : 0;
            String pct = String.format(Locale.US, "%.1f", share);

            out.println("<tr>"
                + "<td>" + Layout.esc(row.getKey()) + "</td>"
                + "<td class='num'>" + (int) slot[0] + "</td>"
                + "<td class='num'>" + Layout.money(slot[1]) + "</td>"
                + "<td><div class='share'><div class='bar'><span style='width:" + pct
                + "%'></span></div><em>" + pct + "%</em></div></td>"
                + "</tr>");
        }

        out.println("</table>");
    }
}