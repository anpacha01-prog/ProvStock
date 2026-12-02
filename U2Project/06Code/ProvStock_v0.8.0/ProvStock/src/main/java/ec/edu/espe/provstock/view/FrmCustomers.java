package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.Role;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * UC-05 Manage customers: CRUD of Customer (customer.json). Only the owner can
 * deactivate customers (DEACTIVATE_CUSTOMERS), and the "Consumidor Final" can not be
 * changed (BR-06). It is also opened from the sale window to register a new customer.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmCustomers extends JDialog {

    private final AppContext context;
    private final CustomerManager customerManager;
    private final List<Customer> shownCustomers = new ArrayList<>();
    private Customer selectedCustomer;
    private Customer registeredCustomer;

    private JTextField txtSearch;
    private DefaultTableModel tblCustomersModel;
    private JTable tblCustomers;
    private JComboBox<String> cmbIdentificationType;
    private JTextField txtIdentificationNumber;
    private JTextField txtName;
    private JTextField txtPhone;
    private JTextField txtEmail;
    private JTextField txtAddress;
    private JLabel lblState;
    private JButton btnSave;
    private JButton btnUpdate;
    private JButton btnDeactivate;

    /**
     * @param identificationNumber the number to register (from a sale), or null
     */
    public FrmCustomers(Window owner, AppContext context, String identificationNumber) {
        super(owner, ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.customerManager = context.getCustomerManager();
        initComponents();
        loadTable(customerManager.getAllCustomers());
        clearForm();
        if (identificationNumber != null) {
            txtIdentificationNumber.setText(identificationNumber);
            if (identificationNumber.length() == 13) {
                cmbIdentificationType.setSelectedItem(Customer.RUC);
            }
            txtName.requestFocusInWindow();
        }
    }

    private void initComponents() {
        setTitle("Gestionar clientes");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnlHeader = SwingSupport.createHeader("Gestión de clientes",
                "Registrar, buscar, actualizar y desactivar clientes (customer.json)");

        txtSearch = new JTextField(22);
        txtSearch.addActionListener(evt -> btnSearchActionPerformed());
        JButton btnSearch = SwingSupport.createPrimaryButton("Buscar");
        btnSearch.addActionListener(evt -> btnSearchActionPerformed());
        JButton btnShowAll = SwingSupport.createButton("Mostrar todos");
        btnShowAll.addActionListener(evt -> {
            txtSearch.setText("");
            loadTable(customerManager.getAllCustomers());
        });
        JPanel pnlSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlSearch.add(new JLabel("Identificación o nombre:"));
        pnlSearch.add(txtSearch);
        pnlSearch.add(btnSearch);
        pnlSearch.add(btnShowAll);

        tblCustomersModel = SwingSupport.createTableModel("Id", "Tipo", "Identificación", "Nombre", "Teléfono",
                "Correo", "Estado");
        tblCustomers = SwingSupport.createTable(tblCustomersModel);
        SwingSupport.setColumnWidths(tblCustomers, 30, 60, 125, 180, 95, 170, 60);
        tblCustomers.getSelectionModel().addListSelectionListener(evt -> {
            int row = SwingSupport.selectedModelRow(tblCustomers);
            if (!evt.getValueIsAdjusting() && row >= 0) {
                showCustomer(shownCustomers.get(row));
            }
        });

        JPanel pnlTable = new JPanel(new BorderLayout());
        pnlTable.add(pnlSearch, BorderLayout.NORTH);
        pnlTable.add(SwingSupport.scroll(tblCustomers, 640, 340), BorderLayout.CENTER);

        cmbIdentificationType = new JComboBox<>(Customer.IDENTIFICATION_TYPES);
        txtIdentificationNumber = new JTextField(16);
        txtName = new JTextField(16);
        txtPhone = new JTextField(16);
        txtEmail = new JTextField(16);
        txtAddress = new JTextField(16);
        lblState = new JLabel(" ");
        lblState.setFont(SwingSupport.LABEL_FONT);

        JPanel pnlForm = SwingSupport.createSection("Datos del cliente");
        SwingSupport.addRow(pnlForm, 0, "Tipo de identificación:", cmbIdentificationType);
        SwingSupport.addRow(pnlForm, 1, "Número:", txtIdentificationNumber);
        SwingSupport.addRow(pnlForm, 2, "Nombre o razón social:", txtName);
        SwingSupport.addRow(pnlForm, 3, "Teléfono:", txtPhone);
        SwingSupport.addRow(pnlForm, 4, "Correo:", txtEmail);
        SwingSupport.addRow(pnlForm, 5, "Dirección:", txtAddress);
        SwingSupport.addRow(pnlForm, 6, "Estado:", lblState);
        SwingSupport.addFiller(pnlForm, 7);

        JButton btnNew = SwingSupport.createButton("Nuevo");
        btnNew.addActionListener(evt -> clearForm());
        btnSave = SwingSupport.createPrimaryButton("Guardar nuevo");
        btnSave.addActionListener(evt -> btnSaveActionPerformed());
        btnUpdate = SwingSupport.createButton("Actualizar");
        btnUpdate.addActionListener(evt -> btnUpdateActionPerformed());
        btnDeactivate = SwingSupport.createDangerButton("Desactivar");
        btnDeactivate.addActionListener(evt -> btnDeactivateActionPerformed());

        JPanel pnlButtons = new JPanel(new java.awt.GridLayout(2, 2, 6, 6));
        pnlButtons.add(btnNew);
        pnlButtons.add(btnSave);
        pnlButtons.add(btnUpdate);
        pnlButtons.add(btnDeactivate);

        JLabel lblNote = new JLabel("<html><small>Cédula y RUC se validan con el dígito verificador.<br>"
                + "Solo el propietario puede desactivar clientes.</small></html>");
        JPanel pnlRight = new JPanel(new BorderLayout(0, 8));
        pnlRight.add(pnlForm, BorderLayout.CENTER);
        JPanel pnlRightBottom = new JPanel(new BorderLayout(0, 6));
        pnlRightBottom.add(pnlButtons, BorderLayout.NORTH);
        pnlRightBottom.add(lblNote, BorderLayout.SOUTH);
        pnlRight.add(pnlRightBottom, BorderLayout.SOUTH);

        JPanel pnlBody = new JPanel(new BorderLayout(12, 0));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlBody.add(pnlTable, BorderLayout.CENTER);
        pnlBody.add(pnlRight, BorderLayout.EAST);

        JButton btnClose = SwingSupport.createButton("Cerrar");
        btnClose.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnClose), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());
    }

    /**
     * @return the customer registered in this window, or null (used by the sale window)
     */
    public Customer getRegisteredCustomer() {
        return registeredCustomer;
    }

    // =====================================================================
    // Read all / Find (UC-05 A1: by identification number or by part of the name)
    // =====================================================================
    private void btnSearchActionPerformed() {
        String text = txtSearch.getText().trim();
        List<Customer> found = new ArrayList<>();
        if (customerManager.isRegistered(text)) {
            found.add(customerManager.findByIdentification(text));
        } else {
            found.addAll(customerManager.searchByName(text));
        }
        loadTable(found);
        if (found.isEmpty()) {
            SwingSupport.showInfo(this, "No se encontraron clientes.");
        }
    }

    private void loadTable(List<Customer> customers) {
        shownCustomers.clear();
        shownCustomers.addAll(customers);
        tblCustomersModel.setRowCount(0);
        for (Customer customer : customers) {
            tblCustomersModel.addRow(new Object[]{customer.getId(), customer.getIdentificationType(),
                customer.getIdentificationNumber(), customer.getName(), customer.getPhone(), customer.getEmail(),
                customer.isActive() ? "Activo" : "Inactivo"});
        }
    }

    private void showCustomer(Customer customer) {
        selectedCustomer = customer;
        cmbIdentificationType.setSelectedItem(customer.getIdentificationType());
        txtIdentificationNumber.setText(customer.getIdentificationNumber());
        txtName.setText(customer.getName());
        txtPhone.setText(customer.getPhone());
        txtEmail.setText(customer.getEmail());
        txtAddress.setText(customer.getAddress());
        //the identification is the key of the customer and can not be changed
        cmbIdentificationType.setEnabled(false);
        txtIdentificationNumber.setEditable(false);
        boolean editable = customer.isActive() && !customer.isFinalConsumer();
        lblState.setText(customer.isFinalConsumer() ? "Consumidor Final (no se modifica)"
                : customer.isActive() ? "Activo" : "Inactivo");
        lblState.setForeground(customer.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(editable);
        btnDeactivate.setEnabled(editable && context.getAccessManager().checkPermission(Role.DEACTIVATE_CUSTOMERS));
    }

    private void clearForm() {
        selectedCustomer = null;
        tblCustomers.clearSelection();
        for (JTextField field : new JTextField[]{txtIdentificationNumber, txtName, txtPhone, txtEmail, txtAddress}) {
            field.setText("");
        }
        cmbIdentificationType.setEnabled(true);
        cmbIdentificationType.setSelectedIndex(0);
        txtIdentificationNumber.setEditable(true);
        lblState.setText("Nuevo cliente");
        lblState.setForeground(SwingSupport.PRIMARY);
        btnSave.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDeactivate.setEnabled(false);
        txtIdentificationNumber.requestFocusInWindow();
    }

    // =====================================================================
    // Create / Update / Delete
    // =====================================================================
    private void btnSaveActionPerformed() {
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            Customer customer = new Customer(0, (String) cmbIdentificationType.getSelectedItem(),
                    SwingSupport.required(txtIdentificationNumber.getText(), "Número"),
                    SwingSupport.required(txtName.getText(), "Nombre"),
                    SwingSupport.optional(txtPhone.getText()), SwingSupport.optional(txtEmail.getText()),
                    SwingSupport.optional(txtAddress.getText()));
            //the rules (identification, e-mail, phone) are checked by CustomerManager
            customerManager.registerCustomer(customer);
            registeredCustomer = customer;
        });
        if (done) {
            SwingSupport.showInfo(this, "Cliente registrado con id " + registeredCustomer.getId() + ".");
            if (getOwner() instanceof FrmSale) {
                dispose();
                return;
            }
            loadTable(customerManager.getAllCustomers());
            clearForm();
        }
    }

    private void btnUpdateActionPerformed() {
        Customer customer = selectedCustomer;
        if (customer == null) {
            SwingSupport.showError(this, "Seleccione un cliente de la tabla.");
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            customer.update(SwingSupport.required(txtName.getText(), "Nombre"),
                    SwingSupport.optional(txtPhone.getText()), SwingSupport.optional(txtEmail.getText()),
                    SwingSupport.optional(txtAddress.getText()));
            customerManager.updateCustomer(customer);
        });
        if (done) {
            SwingSupport.showInfo(this, "Cliente actualizado.");
        }
        loadTable(customerManager.getAllCustomers());
        clearForm();
    }

    private void btnDeactivateActionPerformed() {
        Customer customer = selectedCustomer;
        if (customer == null || !SwingSupport.confirm(this, "¿Desactivar a " + customer.getName() + "?")) {
            return;
        }
        if (SwingSupport.runAndSave(this, context, () -> customerManager.deactivateCustomer(customer))) {
            SwingSupport.showInfo(this, "Cliente desactivado.");
            loadTable(customerManager.getAllCustomers());
            clearForm();
        }
    }
}
