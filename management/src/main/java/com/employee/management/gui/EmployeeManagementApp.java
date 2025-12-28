package com.employee.management.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.query.Query;
import com.employee.management.Employee;

public class EmployeeManagementApp {
    private static SessionFactory sessionFactory;  // Make this static
    private JFrame mainFrame;
    private JTable employeeTable;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private JTextField idField, nameField, salaryField, departmentField, designationField;
    
    // Static block to initialize SessionFactory ONCE
    static {
        try {
            sessionFactory = new Configuration()
                .configure("hibernate.cfg.xml")
                .buildSessionFactory();
            System.out.println("Session Factory created successfully!");
        } catch (Exception e) {
            // Handle in EDT since we can't show dialog from static block
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(null, 
                    "Failed to create Session Factory: " + e.getMessage() + "\n\n" +
                    "Please check:\n" +
                    "1. MySQL is running\n" +
                    "2. Database 'employeedatabase' exists\n" +
                    "3. hibernate.cfg.xml is correct",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
                System.exit(1);  // Exit if database connection fails
            });
        }
    }
    
    public EmployeeManagementApp() {
        if (sessionFactory == null) {
            // Database connection failed, exit
            System.exit(1);
        }
        initializeGUI();
    }
    
    private void initializeGUI() {
        // Create main frame
        mainFrame = new JFrame("Employee Management System");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(1200, 700);
        mainFrame.setLocationRelativeTo(null); // Center on screen
        
        // Set modern look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Create main panel with border layout
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(new Color(240, 240, 245));
        
        // Add header
        mainPanel.add(createHeaderPanel(), BorderLayout.NORTH);
        
        // Add center content
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setLeftComponent(createEmployeeFormPanel());
        splitPane.setRightComponent(createEmployeeListPanel());
        splitPane.setDividerLocation(400);
        splitPane.setResizeWeight(0.3);
        
        mainPanel.add(splitPane, BorderLayout.CENTER);
        
        // Add footer with buttons
        mainPanel.add(createFooterPanel(), BorderLayout.SOUTH);
        
        mainFrame.add(mainPanel);
        mainFrame.setVisible(true);
        
        // Load employees on startup
        loadAllEmployees();
    }
    
    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(41, 128, 185));
        headerPanel.setBorder(new EmptyBorder(10, 15, 10, 15));
        
        // Title
        JLabel titleLabel = new JLabel("EMPLOYEE MANAGEMENT SYSTEM");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel, BorderLayout.WEST);
        
        // Search panel
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        searchPanel.setOpaque(false);
        
        searchField = new JTextField(20);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        searchField.setToolTipText("Search employees by name or department");
        
        JButton searchButton = createStyledButton("Search", new Color(52, 152, 219));
        searchButton.addActionListener(e -> searchEmployees());
        
        searchField.addActionListener(e -> searchEmployees());
        
        JButton clearSearchButton = createStyledButton("Clear", new Color(149, 165, 166));
        clearSearchButton.addActionListener(e -> {
            searchField.setText("");
            loadAllEmployees();
        });
        
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(clearSearchButton);
        
        headerPanel.add(searchPanel, BorderLayout.EAST);
        
        return headerPanel;
    }
    
    private JPanel createEmployeeFormPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBorder(BorderFactory.createCompoundBorder(
            new TitledBorder("Employee Details"),
            new EmptyBorder(10, 10, 10, 10)
        ));
        formPanel.setBackground(Color.WHITE);
        
        // Create form fields with labels
        String[] labels = {"Employee ID:", "Name:", "Salary:", "Department:", "Designation:"};
        JTextField[] fields = new JTextField[5];
        
        for (int i = 0; i < labels.length; i++) {
            JPanel fieldPanel = new JPanel(new BorderLayout(5, 5));
            fieldPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            fieldPanel.setBackground(Color.WHITE);
            
            JLabel label = new JLabel(labels[i]);
            label.setFont(new Font("Segoe UI", Font.BOLD, 13));
            label.setForeground(new Color(44, 62, 80));
            
            fields[i] = new JTextField();
            fields[i].setFont(new Font("Segoe UI", Font.PLAIN, 14));
            fields[i].setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1),
                new EmptyBorder(5, 8, 5, 8)
            ));
            
            fieldPanel.add(label, BorderLayout.NORTH);
            fieldPanel.add(fields[i], BorderLayout.CENTER);
            formPanel.add(fieldPanel);
            formPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }
        
        // Assign fields to instance variables
        idField = fields[0];
        nameField = fields[1];
        salaryField = fields[2];
        departmentField = fields[3];
        designationField = fields[4];
        
        // Make ID field non-editable for adding new records
        idField.setEditable(false);
        idField.setBackground(new Color(245, 245, 245));
        
        return formPanel;
    }
    
    private JPanel createEmployeeListPanel() {
        JPanel listPanel = new JPanel(new BorderLayout(10, 10));
        listPanel.setBorder(BorderFactory.createCompoundBorder(
            new TitledBorder("Employee List"),
            new EmptyBorder(10, 10, 10, 10)
        ));
        listPanel.setBackground(Color.WHITE);
        
        // Create table model
        String[] columns = {"ID", "Name", "Salary", "Department", "Designation"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table non-editable
            }
        };
        
        // Create table
        employeeTable = new JTable(tableModel);
        employeeTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        employeeTable.setRowHeight(30);
        employeeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        employeeTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        employeeTable.getTableHeader().setBackground(new Color(52, 152, 219));
        employeeTable.getTableHeader().setForeground(Color.WHITE);
        
        // Add selection listener
        employeeTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selectedRow = employeeTable.getSelectedRow();
                if (selectedRow >= 0) {
                    displaySelectedEmployee(selectedRow);
                }
            }
        });
        
        // Add double-click listener for editing
        employeeTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = employeeTable.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        displaySelectedEmployee(row);
                    }
                }
            }
        });
        
        // Add scroll pane
        JScrollPane scrollPane = new JScrollPane(employeeTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(189, 195, 199), 1));
        
        listPanel.add(scrollPane, BorderLayout.CENTER);
        
        return listPanel;
    }
    
    private JPanel createFooterPanel() {
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        footerPanel.setBackground(new Color(236, 240, 241));
        footerPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        
        // Create action buttons
        JButton addButton = createStyledButton("Add Employee", new Color(46, 204, 113));
        JButton updateButton = createStyledButton("Update Employee", new Color(52, 152, 219));
        JButton deleteButton = createStyledButton("Delete Employee", new Color(231, 76, 60));
        JButton clearButton = createStyledButton("Clear Form", new Color(149, 165, 166));
        JButton refreshButton = createStyledButton("Refresh List", new Color(155, 89, 182));
        
        // Add action listeners
        addButton.addActionListener(e -> addEmployee());
        updateButton.addActionListener(e -> updateEmployee());
        deleteButton.addActionListener(e -> deleteEmployee());
        clearButton.addActionListener(e -> clearForm());
        refreshButton.addActionListener(e -> loadAllEmployees());
        
        // Add tooltips
        addButton.setToolTipText("Add new employee to database");
        updateButton.setToolTipText("Update selected employee");
        deleteButton.setToolTipText("Delete selected employee");
        clearButton.setToolTipText("Clear form fields");
        refreshButton.setToolTipText("Refresh employee list");
        
        footerPanel.add(addButton);
        footerPanel.add(updateButton);
        footerPanel.add(deleteButton);
        footerPanel.add(clearButton);
        footerPanel.add(refreshButton);
        
        return footerPanel;
    }
    
    private JButton createStyledButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(140, 40));
        
        // Add hover effect
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(bgColor.darker());
            }
            
            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(bgColor);
            }
        });
        
        return button;
    }
    
    private void loadAllEmployees() {
        // FIX: Add explicit generic types
        SwingWorker<List<Employee>, Void> worker = new SwingWorker<List<Employee>, Void>() {
            @Override
            protected List<Employee> doInBackground() throws Exception {
                try (Session session = sessionFactory.openSession()) {
                    Query<Employee> query = session.createQuery("FROM Employee", Employee.class);
                    return query.list();
                } catch (Exception e) {
                    throw new RuntimeException("Error loading employees: " + e.getMessage());
                }
            }
            
            @Override
            protected void done() {
                try {
                    List<Employee> employees = get();
                    tableModel.setRowCount(0); // Clear existing rows
                    
                    for (Employee emp : employees) {
                        Object[] row = {
                            emp.getId(),
                            emp.getName(),
                            emp.getSalary(),
                            emp.getDepartment(),
                            emp.getDesignation()
                        };
                        tableModel.addRow(row);
                    }
                    
                    // Update status
                    updateStatusLabel("Loaded " + employees.size() + " employees");
                    
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Error loading employees: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                }
            }
        };
        
        worker.execute();
    }
    private void searchEmployees() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            loadAllEmployees();
            return;
        }
        
        // CORRECTED: Explicitly specify generic types
        SwingWorker<List<Employee>, Void> worker = new SwingWorker<List<Employee>, Void>() {
            @Override
            protected List<Employee> doInBackground() throws Exception {
                try (Session session = sessionFactory.openSession()) {
                    String hql = "FROM Employee e WHERE e.name LIKE :search OR e.department LIKE :search";
                    Query<Employee> query = session.createQuery(hql, Employee.class);
                    query.setParameter("search", "%" + searchText + "%");
                    return query.list();
                }
            }
            
            @Override
            protected void done() {
                try {
                    List<Employee> employees = get();
                    tableModel.setRowCount(0);
                    
                    for (Employee emp : employees) {
                        Object[] row = {
                            emp.getId(),
                            emp.getName(),
                            emp.getSalary(),
                            emp.getDepartment(),
                            emp.getDesignation()
                        };
                        tableModel.addRow(row);
                    }
                    
                    updateStatusLabel("Found " + employees.size() + " employees matching '" + searchText + "'");
                    
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Error searching employees: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                }
            }
        };
        
        worker.execute();
    }
    
    private void displaySelectedEmployee(int row) {
        try {
            int id = (int) tableModel.getValueAt(row, 0);
            String name = (String) tableModel.getValueAt(row, 1);
            int salary = (int) tableModel.getValueAt(row, 2);
            String department = (String) tableModel.getValueAt(row, 3);
            String designation = (String) tableModel.getValueAt(row, 4);
            
            idField.setText(String.valueOf(id));
            nameField.setText(name);
            salaryField.setText(String.valueOf(salary));
            departmentField.setText(department);
            designationField.setText(designation);
            
        } catch (Exception e) {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(mainFrame,
                    "Error displaying employee: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            });
        }
    }
    
    private void addEmployee() {
        // Validate input
        if (!validateInput()) return;
        
        // FIX: Add explicit generic types
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                try (Session session = sessionFactory.openSession()) {
                    Transaction transaction = session.beginTransaction();
                    
                    Employee employee = new Employee(
                        nameField.getText().trim(),
                        Integer.parseInt(salaryField.getText().trim()),
                        departmentField.getText().trim(),
                        designationField.getText().trim()
                    );
                    
                    session.persist(employee);
                    transaction.commit();
                    
                    // Get the generated ID
                    SwingUtilities.invokeLater(() -> {
                        idField.setText(String.valueOf(employee.getId()));
                    });
                }
                return null;
            }
            
            @Override
            protected void done() {
                try {
                    get(); // Check for exceptions
                    
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Employee added successfully!",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                        
                        loadAllEmployees();
                        clearForm();
                        updateStatusLabel("Employee added successfully");
                    });
                    
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Error adding employee: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                }
            }
        };
        
        worker.execute();
    }
    private void updateEmployee() {
        // Check if an employee is selected
        if (idField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                "Please select an employee to update",
                "Warning",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Validate input
        if (!validateInput()) return;
        
        // FIX: Add explicit generic types
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                try (Session session = sessionFactory.openSession()) {
                    Transaction transaction = session.beginTransaction();
                    
                    int id = Integer.parseInt(idField.getText().trim());
                    Employee employee = session.get(Employee.class, id);
                    
                    if (employee != null) {
                        employee.setName(nameField.getText().trim());
                        employee.setSalary(Integer.parseInt(salaryField.getText().trim()));
                        employee.setDepartment(departmentField.getText().trim());
                        employee.setDesignation(designationField.getText().trim());
                        
                        session.merge(employee);
                        transaction.commit();
                    } else {
                        throw new RuntimeException("Employee not found with ID: " + id);
                    }
                }
                return null;
            }
            
            @Override
            protected void done() {
                try {
                    get();
                    
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Employee updated successfully!",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                        
                        loadAllEmployees();
                        updateStatusLabel("Employee updated successfully");
                    });
                    
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Error updating employee: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                }
            }
        };
        
        worker.execute();
    }
    private void deleteEmployee() {
        // Check if an employee is selected
        if (idField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                "Please select an employee to delete",
                "Warning",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(mainFrame,
            "Are you sure you want to delete this employee?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        
        // FIX: Add explicit generic types
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                try (Session session = sessionFactory.openSession()) {
                    Transaction transaction = session.beginTransaction();
                    
                    int id = Integer.parseInt(idField.getText().trim());
                    Employee employee = session.get(Employee.class, id);
                    
                    if (employee != null) {
                        session.remove(employee);
                        transaction.commit();
                    } else {
                        throw new RuntimeException("Employee not found with ID: " + id);
                    }
                }
                return null;
            }
            
            @Override
            protected void done() {
                try {
                    get();
                    
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Employee deleted successfully!",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                        
                        loadAllEmployees();
                        clearForm();
                        updateStatusLabel("Employee deleted successfully");
                    });
                    
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(mainFrame,
                            "Error deleting employee: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                }
            }
        };
        
        worker.execute();
    }
    
    private boolean validateInput() {
        // Validate name
        if (nameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                "Name is required",
                "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            nameField.requestFocus();
            return false;
        }
        
        // Validate salary
        try {
            int salary = Integer.parseInt(salaryField.getText().trim());
            if (salary < 0) {
                JOptionPane.showMessageDialog(mainFrame,
                    "Salary must be positive",
                    "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
                salaryField.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(mainFrame,
                "Salary must be a valid number",
                "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            salaryField.requestFocus();
            return false;
        }
        
        // Validate department
        if (departmentField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                "Department is required",
                "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            departmentField.requestFocus();
            return false;
        }
        
        // Validate designation
        if (designationField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                "Designation is required",
                "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            designationField.requestFocus();
            return false;
        }
        
        return true;
    }
    
    private void clearForm() {
        idField.setText("");
        nameField.setText("");
        salaryField.setText("");
        departmentField.setText("");
        designationField.setText("");
        employeeTable.clearSelection();
    }
    
    private void updateStatusLabel(String message) {
        // This could be implemented if you add a status bar
        System.out.println("Status: " + message);
    }
    
    public static void main(String[] args) {
        // Run on Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            try {
                new EmployeeManagementApp();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                    "Failed to start application: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}