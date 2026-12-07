import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and deletes expenses in the MySQL table "expenses".
 * (ExpenseServlet already INSERTs into the same table.)
 *
 * If the primary-key column of your table is not called "id",
 * change ID_COLUMN below.
 */
public class ExpenseDAO {

    private static final String ID_COLUMN = "id";

    // Every expense, newest first
    public static List<Expense> findAll() throws SQLException {

        String sql = "SELECT " + ID_COLUMN + ", expense_name, amount, category, "
                   + "expense_date, payment_method, description, notes "
                   + "FROM expenses ORDER BY expense_date DESC, " + ID_COLUMN + " DESC";

        List<Expense> list = new ArrayList<Expense>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                Expense e = new Expense(
                        rs.getString("expense_name"),
                        rs.getDouble("amount"),
                        rs.getString("category"),
                        String.valueOf(rs.getDate("expense_date")),   // YYYY-MM-DD
                        rs.getString("payment_method"),
                        rs.getString("description"),
                        rs.getString("notes"));
                e.setId(rs.getInt(ID_COLUMN));
                list.add(e);
            }
        }
        return list;
    }

    // Delete one expense by its id; returns true if a row was removed
    public static boolean deleteById(int id) throws SQLException {

        String sql = "DELETE FROM expenses WHERE " + ID_COLUMN + " = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }
}