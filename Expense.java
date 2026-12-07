import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Expense implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;                 // primary key from MySQL (0 if not from the database)
    private String expenseName;
    private double amount;
    private String category;
    private String date;
    private String paymentMethod;
    private String description;
    private String notes;

    public Expense(String expenseName, double amount,
                   String category, String date,
                   String paymentMethod, String description,
                   String notes) {

        this.expenseName = expenseName;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.paymentMethod = paymentMethod;
        this.description = description;
        this.notes = notes;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getExpenseName() {
        return expenseName;
    }

    public double getAmount() {
        return amount;
    }

    public String getCategory() {
        return category;
    }

    public String getDate() {
        return date;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getDescription() {
        return description;
    }

    public String getNotes() {
        return notes;
    }

    @SuppressWarnings("unchecked")
    public static List<Expense> getList(HttpSession session) {

        List<Expense> list =
            (List<Expense>) session.getAttribute("expenses");

        if (list == null) {
            list = new ArrayList<>();
            session.setAttribute("expenses", list);
        }

        return list;
    }
}