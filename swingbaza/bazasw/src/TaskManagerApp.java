import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

class Task {
    int id;
    String title;
    String description;
    boolean isDone;

    public Task(int id, String title, String description, boolean isDone) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.isDone = isDone;
    }
}

public class TaskManagerApp extends JFrame {

    private JTable table;
    private DefaultTableModel tableModel;
    private JButton loadButton;
    private JButton addButton;
    private JLabel statusLabel;
    private JProgressBar progressBar;

    private final String DB_URL = "jdbc:mysql://localhost:3306/sqlite_4td";
    private final String DB_USER = "root";
    private final String DB_PASSWORD = "password";

    public TaskManagerApp() {
        super("Prosty Menedżer Zadań");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(600, 400);
        setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(new Object[]{"ID", "Tytuł", "Opis", "Wykonane"}, 0);
        table = new JTable(tableModel);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel panel = new JPanel();
        loadButton = new JButton("Wczytaj Zadania");
        addButton = new JButton("Dodaj Zadanie");
        panel.add(loadButton);
        panel.add(addButton);
        add(panel, BorderLayout.NORTH);

        statusLabel = new JLabel("Gotowe.");
        add(statusLabel, BorderLayout.SOUTH);

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        add(progressBar, BorderLayout.PAGE_END);

        loadButton.addActionListener(this::loadTasksAction);
        addButton.addActionListener(this::addTaskAction);

        setVisible(true);
    }

    private void loadTasksAction(ActionEvent e) {
        loadButton.setEnabled(false);
        statusLabel.setText("Ładowanie danych... Proszę czekać.");
        progressBar.setVisible(true);
        new LoadTasksWorker().execute();
    }

    private void addTaskAction(ActionEvent e) {
        String title = JOptionPane.showInputDialog(this, "Podaj tytuł zadania:");
        if (title == null || title.trim().isEmpty()) return;

        String desc = JOptionPane.showInputDialog(this, "Podaj opis zadania:");
        if (desc == null) desc = "";

        addButton.setEnabled(false);
        statusLabel.setText("Dodawanie zadania...");
        progressBar.setVisible(true);
        new AddTaskWorker(new Task(0, title, desc, false)).execute();
    }

    class LoadTasksWorker extends SwingWorker<List<Task>, Void> {
        @Override
        protected List<Task> doInBackground() throws Exception {
            List<Task> tasks = new ArrayList<>();
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM tasks")) {

                Thread.sleep(4000);
                while (rs.next()) {
                    tasks.add(new Task(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getBoolean("is_done")
                    ));
                }
            }
            return tasks;
        }

        @Override
        protected void done() {
            try {
                List<Task> tasks = get();
                tableModel.setRowCount(0);
                for (Task t : tasks) {
                    tableModel.addRow(new Object[]{t.id, t.title, t.description, t.isDone});
                }
                statusLabel.setText("Gotowe. Wczytano " + tasks.size() + " zadań.");
            } catch (Exception ex) {
                statusLabel.setText("Błąd podczas ładowania danych: " + ex.getMessage());
            } finally {
                loadButton.setEnabled(true);
                progressBar.setVisible(false);
            }
        }
    }

    class AddTaskWorker extends SwingWorker<Boolean, Void> {
        private final Task task;

        public AddTaskWorker(Task task) {
            this.task = task;
        }

        @Override
        protected Boolean doInBackground() throws Exception {
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                 PreparedStatement ps = conn.prepareStatement("INSERT INTO tasks (title, description, is_done) VALUES (?, ?, ?)")) {

                ps.setString(1, task.title);
                ps.setString(2, task.description);
                ps.setBoolean(3, task.isDone);
                int rows = ps.executeUpdate();
                return rows > 0;
            }
        }

        @Override
        protected void done() {
            try {
                boolean success = get();
                if (success) {
                    statusLabel.setText("Zadanie dodane pomyślnie!");
                    new LoadTasksWorker().execute();
                } else {
                    statusLabel.setText("Nie udało się dodać zadania.");
                }
            } catch (Exception ex) {
                statusLabel.setText("Błąd podczas dodawania: " + ex.getMessage());
            } finally {
                addButton.setEnabled(true);
                progressBar.setVisible(false);
            }
        }
    }

    public static void main(String[] args) {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null, "Nie znaleziono sterownika MySQL: " + e.getMessage());
            return;
        }

        SwingUtilities.invokeLater(TaskManagerApp::new);
    }
}
