import java.util.Locale;

/**
 * Shared page layout for the servlets.
 *
 * Layout.top(...)    prints the <head>, the navbar and opens <main>
 * Layout.bottom()    closes <main> and prints the footer
 * Layout.esc(...)    makes user text safe to print inside HTML
 * Layout.money(...)  formats an amount as rupees, e.g. &#8377;2,222.00
 *
 * Usage inside a servlet:
 *
 *   out.println(Layout.top("Expense Added", "expenses", "result-page"));
 *   ... page content ...
 *   out.println(Layout.bottom());
 *
 * title      = text for the browser tab
 * active     = which menu link is highlighted:
 *              "home", "expenses", "budget", "history", "summary" or "compare"
 * mainClass  = CSS class of <main>: "result-page" or "card"
 *
 * The links are relative (style.css, index.html ...), so they work
 * from /expensemate/addExpense and /expensemate/history.
 */
public class Layout {

    public static String top(String title, String active, String mainClass) {
        if (mainClass == null || mainClass.trim().isEmpty()) {
            mainClass = "page";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html lang='en'>\n");
        sb.append("<head>\n");
        sb.append("<meta charset='UTF-8'>\n");
        sb.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>\n");
        sb.append("<title>").append(esc(title)).append(" | ExpenseMate</title>\n");
        sb.append("<link rel='stylesheet' href='style.css'>\n");
        sb.append("</head>\n");
        sb.append("<body>\n");

        sb.append("<header class='navbar'>\n");
        sb.append("  <a href='index.html' class='brand'>\n");
        sb.append("    <div class='brand-icon'>&#8377;</div>\n");
        sb.append("    <div>\n");
        sb.append("      <h2>Expense<span>Mate</span></h2>\n");
        sb.append("      <p>PERSONAL FINANCE</p>\n");
        sb.append("    </div>\n");
        sb.append("  </a>\n");
        sb.append("  <nav class='nav-links'>\n");
        sb.append(link("index.html", "Home", "home", active));
        sb.append(link("expense.html", "Expenses", "expenses", active));
        sb.append(link("budget.html", "Budget", "budget", active));
        sb.append(link("history", "History", "history", active));
        sb.append(link("summary", "Summary", "summary", active));
        sb.append(link("compare", "Compare", "compare", active));
        sb.append("  </nav>\n");
        sb.append("</header>\n");

        sb.append("<main class='").append(mainClass).append("'>\n");
        return sb.toString();
    }

    public static String bottom() {
        StringBuilder sb = new StringBuilder();
        sb.append("</main>\n");
        sb.append("<footer class='site-footer'>\n");
        sb.append("  <strong>Expense<span>Mate</span></strong>\n");
        sb.append("  <p>Personal Expense &amp; Budget Management System</p>\n");
        sb.append("  <p>&copy; 2026 ExpenseMate</p>\n");
        sb.append("</footer>\n");
        sb.append("</body>\n");
        sb.append("</html>\n");
        return sb.toString();
    }

    /** Formats an amount as rupees with 2 decimals, e.g. &#8377;2,222.00 */
    public static String money(double value) {
        return "&#8377;" + String.format(Locale.US, "%,.2f", value);
    }

    /** Escapes text so what the user typed can never break the page. */
    public static String esc(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }

    private static String link(String href, String label, String key, String active) {
        String cls = key.equals(active) ? " class='active'" : "";
        return "    <a href='" + href + "'" + cls + ">" + label + "</a>\n";
    }
}