
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
        "jdbc:mysql://localhost:3306/expensemate";

    private static final String USER = "root";

    // Read password from Windows environment variable
    private static final String PASSWORD =
        System.getenv("EXPENSEMATE_DB_PASSWORD");

    public static Connection getConnection() throws SQLException {

        if (PASSWORD == null || PASSWORD.isEmpty()) {
            throw new SQLException(
                "EXPENSEMATE_DB_PASSWORD environment variable is not set."
            );
        }

        // Load MySQL driver
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "MySQL driver not found in WEB-INF/lib.", e
            );
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
