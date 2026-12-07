
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.WebServlet;

import java.io.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@WebServlet("/addExpense")
public class ExpenseServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String expenseName = request.getParameter("expenseName");
        String amountText = request.getParameter("amount");
        String category = request.getParameter("category");
        String date = request.getParameter("date");
        String paymentMethod = request.getParameter("paymentMethod");
        String description = request.getParameter("description");
        String notes = request.getParameter("notes");

        String expenseType = request.getParameter("expenseType");
        if (!"Wanted".equals(expenseType)) {
            expenseType = "Needed";
        }

        boolean recurring = request.getParameter("recurring") != null;

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        double amountValue;

        try {
            amountValue = Double.parseDouble(amountText);
        } catch (Exception e) {
            amountValue = -1;
        }

        boolean badName = expenseName == null
                || expenseName.trim().length() < 3;
        boolean badAmount = !Double.isFinite(amountValue)
                || amountValue <= 0;
        boolean badCategory = category == null
                || category.trim().isEmpty();
        boolean badDate = date == null || date.trim().isEmpty();

        if (badName || badAmount || badCategory || badDate) {
            out.println(Layout.top("Error", "expenses", "result-page"));
            out.println("<div class='error-icon'>!</div>");
            out.println("<h1>Could not add expense</h1>");
            out.println("<p class='sub'>Please enter a name (at least "
                    + "3 letters), a valid amount, a category and a date.</p>");
            out.println("<div class='button-area'>");
            out.println("<a href='expense.html' class='add-button'>"
                    + "Back to form</a>");
            out.println("</div>");
            out.println(Layout.bottom());
            return;
        }

        String sql = "INSERT INTO expenses "
                + "(expense_name, amount, category, expense_date, "
                + "payment_method, description, notes, expense_type, recurring) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, expenseName.trim());
            statement.setDouble(2, amountValue);
            statement.setString(3, category);
            statement.setDate(4, java.sql.Date.valueOf(date));
            statement.setString(5, paymentMethod);
            statement.setString(6, description);
            statement.setString(7, notes);
            statement.setString(8, expenseType);
            statement.setBoolean(9, recurring);

            int rowsInserted = statement.executeUpdate();

            if (rowsInserted != 1) {
                throw new SQLException("The expense was not saved.");
            }

        } catch (IllegalArgumentException e) {
            showError(out, "Please enter a valid date in the date field.");
            return;
        } catch (SQLException e) {
            log("Failed to save expense to MySQL.", e);
            showError(out, "The expense could not be saved to the database. "
                    + "Please check the server configuration and try again.");
            return;
        }

        // Show success only after MySQL confirms the insert.
        out.println(Layout.top("Expense Added", "expenses", "result-page"));
        out.println("<div class='success-icon'>&#10003;</div>");
        out.println("<h1>Expense Added Successfully!</h1>");
        out.println("<p class='sub'>Your expense has been saved permanently "
                + "in the ExpenseMate database.</p>");

        out.println("<div class='details'>");
        out.println(row("Expense Name", Layout.esc(expenseName)));
        out.println(row("Amount",
                "&#8377;" + String.format("%,.2f", amountValue)));
        out.println(row("Category", Layout.esc(category)));
        out.println(row("Date", Layout.esc(date)));
        out.println(row("Payment Method", Layout.esc(paymentMethod)));
        out.println(row("Expense Type", Layout.esc(expenseType)));
        out.println(row("Recurring", recurring ? "Yes, every month" : "No"));
        out.println(row("Description", Layout.esc(description)));
        out.println(row("Notes", Layout.esc(notes)));
        out.println("</div>");

        out.println("<div class='button-area'>");
        out.println("<a href='expense.html' class='cancel'>+ Add Another</a>");
        out.println("<a href='history' class='add-button'>View History</a>");
        out.println("</div>");
        out.println(Layout.bottom());
    }

    private void showError(PrintWriter out, String message) {
        out.println(Layout.top("Error", "expenses", "result-page"));
        out.println("<div class='error-icon'>!</div>");
        out.println("<h1>Could not add expense</h1>");
        out.println("<p class='sub'>" + Layout.esc(message) + "</p>");
        out.println("<div class='button-area'>");
        out.println("<a href='expense.html' class='add-button'>Back to form</a>");
        out.println("</div>");
        out.println(Layout.bottom());
    }

    private String row(String label, String value) {
        return "<div class='row'><span class='label'>" + label
                + "</span><span class='value'>" + value + "</span></div>";
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect("expense.html");
    }
}
