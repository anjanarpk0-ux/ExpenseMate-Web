
public class DBTest {
    public static void main(String[] args) {
        try (java.sql.Connection connection =
                 DBConnection.getConnection()) {

            System.out.println("SUCCESS: Connected to ExpenseMate database!");
            System.out.println("Database: "
                    + connection.getCatalog());

        } catch (Exception e) {
            System.out.println("CONNECTION FAILED: " + e.getMessage());
        }
    }
}
