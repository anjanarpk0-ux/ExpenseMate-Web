import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/history")
public class HistoryServlet extends HttpServlet {

    // The same categories as the dropdown on expense.html
    private static final String[] CATEGORIES =
        {"Food", "Travel", "Shopping", "Education", "Bills", "Entertainment", "Other"};

    // ---------- SHOW THE TABLE (filter + count + total + average) ----------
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
            showError(out, "The expenses could not be read from the database.");
            return;
        }

        // FILTER: the category the user picked ("" means all categories)
        String filter = cleanCategory(request.getParameter("category"));

        // PROCESS: keep the matching rows, count them, add up the amounts
        List<Expense> shown = new ArrayList<Expense>();
        double total = 0;
        for (Expense e : expenses) {
            if (filter.isEmpty() || filter.equals(e.getCategory())) {
                shown.add(e);
                total += e.getAmount();
            }
        }
        int count = shown.size();
        double average = (count == 0) ? 0 : total / count;

        // DISPLAY
        out.println(Layout.top("Expense History", "history", "card"));
        out.println("<h1>Expense History</h1>");

        if (filter.isEmpty()) {
            out.println("<p class='sub'>All expenses saved in the database.</p>");
        } else {
            out.println("<p class='sub'>Showing only <strong>" + filter + "</strong> expenses.</p>");
        }

        if (expenses.isEmpty()) {
            // Nothing saved yet
            out.println("<p class='sub'>No expenses added yet.</p>");
        } else {

            // Filter bar
            out.println("<form action='history' method='get' class='filter-bar'>");
            out.println("<label for='category'>Filter by category</label>");
            out.println("<select name='category' id='category'>");
            out.println("<option value=''" + (filter.isEmpty() ? " selected" : "")
                      + ">All Categories</option>");
            for (String c : CATEGORIES) {
                out.println("<option value='" + c + "'"
                          + (c.equals(filter) ? " selected" : "") + ">" + c + "</option>");
            }
            out.println("</select>");
            out.println("<button type='submit' class='apply-button'>Apply</button>");
            if (!filter.isEmpty()) {
                out.println("<a href='history' class='reset-link'>Clear filter</a>");
            }
            out.println("</form>");

            if (count == 0) {
                // Expenses exist, but none in this category
                out.println("<p class='sub'>No " + filter + " expenses yet.</p>");
            } else {

                // Count, total and average of the rows shown
                out.println("<div class='stat-grid'>");
                out.println("<div class='stat'><span>Entries</span><strong>"
                          + count + "</strong></div>");
                out.println("<div class='stat'><span>Total spent</span><strong>"
                          + Layout.money(total) + "</strong></div>");
                out.println("<div class='stat'><span>Average expense</span><strong>"
                          + Layout.money(average) + "</strong></div>");
                out.println("</div>");

                out.println("<table>");
                out.println("<tr><th>#</th><th>Name</th><th>Amount</th>"
                          + "<th>Category</th><th>Date</th>"
                          + "<th>Payment</th><th>Description</th>"
                          + "<th>Action</th></tr>");

                for (int k = 0; k < count; k++) {
                    Expense e = shown.get(k);

                    out.println("<tr>"
                        + "<td>" + (k + 1) + "</td>"
                        + "<td>" + Layout.esc(e.getExpenseName()) + "</td>"
                        + "<td class='amount-cell'>" + Layout.money(e.getAmount()) + "</td>"
                        + "<td>" + Layout.esc(e.getCategory()) + "</td>"
                        + "<td>" + Layout.esc(e.getDate()) + "</td>"
                        + "<td>" + Layout.esc(e.getPaymentMethod()) + "</td>"
                        + "<td>" + Layout.esc(e.getDescription()) + "</td>"
                        + "<td>"
                        + "<form action='history' method='post'>"
                        + "<input type='hidden' name='id' value='" + e.getId() + "'>"
                        + "<input type='hidden' name='category' value='" + Layout.esc(filter) + "'>"
                        + "<button type='submit' class='delete-button'>Delete</button>"
                        + "</form>"
                        + "</td>"
                        + "</tr>");
                }

                out.println("</table>");
            }
        }

        out.println("<div class='button-area'>");
        if (!expenses.isEmpty()) {
            out.println("<a href='summary' class='cancel'>View Summary</a>");
        }
        out.println("<a href='expense.html' class='add-button'>+ Add Expense</a>");
        out.println("</div>");
        out.println(Layout.bottom());
    }

    // ---------- DELETE ONE ROW ----------
    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        try {
            int id = Integer.parseInt(request.getParameter("id"));
            ExpenseDAO.deleteById(id);
        } catch (NumberFormatException e) {
            // bad or missing id: ignore and just show the table again
        } catch (SQLException e) {
            log("Failed to delete expense from MySQL.", e);
            response.setContentType("text/html;charset=UTF-8");
            showError(response.getWriter(), "The expense could not be deleted from the database.");
            return;
        }

        // Go back to the same filter the user was looking at
        String filter = cleanCategory(request.getParameter("category"));
        String where = filter.isEmpty()
                ? "history"
                : "history?category=" + URLEncoder.encode(filter, "UTF-8");

        // Redirect so a browser refresh does not delete again
        response.sendRedirect(where);
    }

    private void showError(PrintWriter out, String message) {
        out.println(Layout.top("Error", "history", "result-page"));
        out.println("<div class='error-icon'>!</div>");
        out.println("<h1>Something went wrong</h1>");
        out.println("<p class='sub'>" + Layout.esc(message) + "</p>");
        out.println("<div class='button-area'>");
        out.println("<a href='history' class='add-button'>Back to History</a>");
        out.println("</div>");
        out.println(Layout.bottom());
    }

    // Only accept a category that is really in the list; anything else = all
    private static String cleanCategory(String value) {
        if (value == null) {
            return "";
        }
        for (String c : CATEGORIES) {
            if (c.equals(value.trim())) {
                return c;
            }
        }
        return "";
    }
}