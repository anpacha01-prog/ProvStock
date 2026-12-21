package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.Role;
import java.awt.Color;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-05 Manage customers (RF02): CRUD of Customer, as a JFrame Form.
 * Create (Guardar nuevo), Read all and Find (by identification or name), Update (name, phone,
 * e-mail, address; the identification never changes, BR-08) and Delete (Desactivar, only the
 * owner: permission DEACTIVATE_CUSTOMERS). CustomerManager and Customer check the data: the
 * cédula and the RUC with their check digit, the e-mail and the phone.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmCustomers extends javax.swing.JFrame {

    private final AppContext context;
    private final CustomerManager customerManager;
    private final boolean canDeactivate;
    private final List<Customer> shownCustomers = new ArrayList<>();
    private Customer selectedCustomer;

    /**
     * Creates new form FrmCustomers
     */
    public FrmCustomers(AppContext context) {
        this.context = context;
        this.customerManager = context.getCustomerManager();
        context.getAccessManager().requirePermission(Role.MANAGE_CUSTOMERS);
        this.canDeactivate = context.getAccessManager().checkPermission(Role.DEACTIVATE_CUSTOMERS);
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        prepareComponents();
        loadTable(customerManager.searchByName(""));
        clearForm();
        context.onRestore(this, this::showCurrentData);
    }

    /**
     * After a change that could not be saved: the table shows the current data and the form
     * keeps what the user typed.
     */
    private void showCurrentData() {
        String number = selectedCustomer == null ? null : selectedCustomer.getIdentificationNumber();
        loadTable(findCustomers(txtSearch.getText().trim(), chkInactive.isSelected()));
        selectedCustomer = number != null && customerManager.isRegistered(number)
                ? customerManager.findByIdentification(number) : null;
    }

    private void prepareComponents() {
        cmbIdentificationType.removeAllItems();
        for (String type : Customer.IDENTIFICATION_TYPES) {
            cmbIdentificationType.addItem(type);
        }
        tblCustomers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblCustomers.setRowHeight(24);
        tblCustomers.setFillsViewportHeight(true);
        tblCustomers.setAutoCreateRowSorter(true);
        tblCustomers.getTableHeader().setReorderingAllowed(false);
        tblCustomers.setDefaultRenderer(Object.class, new CustomerRenderer());
        SwingSupport.setColumnWidths(tblCustomers, 120, 70, 190, 100, 150, 110, 60);
        tblCustomers.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                int row = SwingSupport.selectedModelRow(tblCustomers);
                if (row >= 0) {
                    showCustomer(shownCustomers.get(row));
                }
            }
        });
        //only the owner deactivates customers
        btnDeactivate.setVisible(canDeactivate);
        btnReactivate.setVisible(canDeactivate);
        chkInactive.setVisible(canDeactivate);
    }

    // =====================================================================
    // Read all / Find
    // =====================================================================
    private void searchCustomers() {
        SwingSupport.runSafely(this, () -> {
            List<Customer> found = findCustomers(txtSearch.getText().trim(), chkInactive.isSelected());
            loadTable(found);
            if (found.isEmpty()) {
                SwingSupport.showInfo(this, "No se encontraron clientes.");
            }
        });
    }

    /**
     * A complete identification finds that customer; any other text is searched in the
     * identification and in the name.
     */
    private List<Customer> findCustomers(String text, boolean includeInactive) {
        List<Customer> found = new ArrayList<>();
        if (!text.isEmpty() && customerManager.isRegistered(text)) {
            Customer customer = customerManager.findByIdentification(text);
            if (customer.isActive() || includeInactive) {
                found.add(customer);
            }
            return found;
        }
        String search = text.toLowerCase();
        for (Customer customer : customerManager.getAllCustomers()) {
            boolean matches = customer.getName().toLowerCase().contains(search)
                    || customer.getIdentificationNumber().contains(search);
            if (matches && (customer.isActive() || includeInactive)) {
                found.add(customer);
            }
        }
        return found;
    }

    private void showAllCustomers() {
        txtSearch.setText("");
        SwingSupport.runSafely(this, () -> loadTable(findCustomers("", chkInactive.isSelected())));
    }

    private void loadTable(List<Customer> list) {
        SwingSupport.clearSelection(tblCustomers);
        shownCustomers.clear();
        shownCustomers.addAll(list);
        DefaultTableModel model = (DefaultTableModel) tblCustomers.getModel();
        model.setRowCount(0);
        for (Customer customer : list) {
            model.addRow(new Object[]{customer.getIdentificationNumber(), typeLabel(customer.getIdentificationType()),
                customer.getName(), customer.getPhone(), customer.getEmail(), customer.getAddress(),
                customer.isActive() ? "Activo" : "Inactivo"});
        }
    }

    private static String typeLabel(String type) {
        switch (type) {
            case Customer.CEDULA:
                return "Cédula";
            case Customer.PASSPORT:
                return "Pasaporte";
            default:
                return type;
        }
    }

    private void showCustomer(Customer customer) {
        selectedCustomer = customer;
        //the identification and its type never change (BR-08): only the contact data can be edited
        cmbIdentificationType.setEnabled(false);
        cmbIdentificationType.setSelectedItem(customer.getIdentificationType());
        txtIdentificationNumber.setText(customer.getIdentificationNumber());
        txtIdentificationNumber.setEditable(false);
        txtName.setText(customer.getName());
        txtPhone.setText(customer.getPhone());
        txtEmail.setText(customer.getEmail());
        txtAddress.setText(customer.getAddress());
        boolean editable = customer.isActive() && !customer.isFinalConsumer();
        lblState.setText(customer.isFinalConsumer() ? "Consumidor Final (fijo)"
                : customer.isActive() ? "Activo" : "Inactivo");
        lblState.setForeground(customer.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(editable);
        btnDeactivate.setEnabled(editable);
        btnReactivate.setEnabled(!customer.isActive());
    }

    private void clearForm() {
        selectedCustomer = null;
        tblCustomers.clearSelection();
        for (JTextField field : new JTextField[]{txtIdentificationNumber, txtName, txtPhone, txtEmail, txtAddress}) {
            field.setText("");
        }
        cmbIdentificationType.setSelectedIndex(0);
        cmbIdentificationType.setEnabled(true);
        txtIdentificationNumber.setEditable(true);
        lblState.setText("Nuevo cliente");
        lblState.setForeground(SwingSupport.INK);
        btnSave.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDeactivate.setEnabled(false);
        btnReactivate.setEnabled(false);
        txtIdentificationNumber.requestFocusInWindow();
    }

    // =====================================================================
    // Create, update, deactivate
    // =====================================================================
    private void saveNewCustomer() {
        Customer[] created = new Customer[1];
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            Customer customer = new Customer(0, (String) cmbIdentificationType.getSelectedItem(),
                    SwingSupport.required(txtIdentificationNumber.getText(), "Identificación"),
                    SwingSupport.required(txtName.getText(), "Nombre"), SwingSupport.optional(txtPhone.getText()),
                    SwingSupport.optional(txtEmail.getText()), SwingSupport.optional(txtAddress.getText()));
            customerManager.registerCustomer(customer);
            created[0] = customer;
        });
        if (done) {
            SwingSupport.showInfo(this, "Cliente registrado con id " + created[0].getId() + ".");
            showAllCustomers();
            clearForm();
        }
    }

    private void updateCustomer() {
        if (selectedCustomer == null) {
            SwingSupport.showError(this, "Seleccione un cliente de la tabla.");
            return;
        }
        Customer customer = selectedCustomer;
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            customer.update(SwingSupport.required(txtName.getText(), "Nombre"), SwingSupport.optional(txtPhone.getText()),
                    SwingSupport.optional(txtEmail.getText()), SwingSupport.optional(txtAddress.getText()));
            customerManager.updateCustomer(customer);
        });
        if (done) {
            SwingSupport.showInfo(this, "Cliente actualizado.");
            searchCustomers();
            clearForm();
        }
    }

    private void deactivateCustomer() {
        if (selectedCustomer == null) {
            SwingSupport.showError(this, "Seleccione un cliente de la tabla.");
            return;
        }
        Customer customer = selectedCustomer;
        if (!SwingSupport.confirm(this, "¿Desactivar al cliente " + customer.getName()
                + "?\nYa no aparecerá en las ventas nuevas; sus ventas anteriores se conservan.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> customerManager.deactivateCustomer(customer));
        if (done) {
            SwingSupport.showInfo(this, "Cliente desactivado.");
            showAllCustomers();
            clearForm();
        }
    }

    private void reactivateCustomer() {
        if (selectedCustomer == null) {
            SwingSupport.showError(this, "Seleccione un cliente de la tabla.");
            return;
        }
        Customer customer = selectedCustomer;
        if (!SwingSupport.confirm(this, "¿Reactivar al cliente " + customer.getName() + "?\nVolverá a aparecer en las ventas nuevas.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> customerManager.reactivateCustomer(customer));
        if (done) {
            SwingSupport.showInfo(this, "Cliente reactivado.");
            searchCustomers();
            clearForm();
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        chkInactive = new javax.swing.JCheckBox();
        btnSearch = new javax.swing.JButton();
        btnShowAll = new javax.swing.JButton();
        scrCustomers = new javax.swing.JScrollPane();
        tblCustomers = new javax.swing.JTable();
        lblLegend = new javax.swing.JLabel();
        lblCustomerData = new javax.swing.JLabel();
        lblIdentificationType = new javax.swing.JLabel();
        cmbIdentificationType = new javax.swing.JComboBox<>();
        lblIdentificationNumber = new javax.swing.JLabel();
        txtIdentificationNumber = new javax.swing.JTextField();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblPhone = new javax.swing.JLabel();
        txtPhone = new javax.swing.JTextField();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblAddress = new javax.swing.JLabel();
        txtAddress = new javax.swing.JTextField();
        lblStateTitle = new javax.swing.JLabel();
        lblState = new javax.swing.JLabel();
        btnNew = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnDeactivate = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnReactivate = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gestionar clientes");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Gestión de clientes");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Registrar, buscar, actualizar, desactivar y reactivar clientes (RF02)");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1148, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1148, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 28, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 8, Short.MAX_VALUE))
        );

        pnlAccent.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlAccentLayout = new javax.swing.GroupLayout(pnlAccent);
        pnlAccent.setLayout(pnlAccentLayout);
        pnlAccentLayout.setHorizontalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1180, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        lblSearch.setText("Identificación o nombre:");

        txtSearch.setText("");
        txtSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtSearchActionPerformed(evt);
            }
        });

        chkInactive.setText("Incluir inactivos");

        btnSearch.setBackground(new java.awt.Color(234, 88, 12));
        btnSearch.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Buscar");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        btnShowAll.setText("Mostrar todos");
        btnShowAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnShowAllActionPerformed(evt);
            }
        });

        tblCustomers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Identificación", "Tipo", "Nombre", "Teléfono", "Correo", "Dirección", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrCustomers.setViewportView(tblCustomers);

        lblLegend.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblLegend.setForeground(new java.awt.Color(82, 82, 82));
        lblLegend.setText("El Consumidor Final (9999999999999) se usa en las ventas sin datos: no se modifica ni se desactiva.");

        lblCustomerData.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblCustomerData.setForeground(new java.awt.Color(17, 17, 17));
        lblCustomerData.setText("Datos del cliente");

        lblIdentificationType.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblIdentificationType.setText("Tipo:");


        lblIdentificationNumber.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblIdentificationNumber.setText("Identificación:");

        txtIdentificationNumber.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtIdentificationNumber.setText("");

        lblName.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblName.setText("Nombre:");

        txtName.setText("");

        lblPhone.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblPhone.setText("Teléfono:");

        txtPhone.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtPhone.setText("");

        lblEmail.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblEmail.setText("Correo:");

        txtEmail.setText("");

        lblAddress.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblAddress.setText("Dirección:");

        txtAddress.setText("");

        lblStateTitle.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblStateTitle.setText("Estado:");

        lblState.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblState.setForeground(new java.awt.Color(17, 17, 17));
        lblState.setText("Nuevo cliente");

        btnNew.setText("Nuevo");
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(234, 88, 12));
        btnSave.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Guardar nuevo");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        btnUpdate.setText("Actualizar");
        btnUpdate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateActionPerformed(evt);
            }
        });

        btnDeactivate.setBackground(new java.awt.Color(185, 28, 28));
        btnDeactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnDeactivate.setText("Desactivar");
        btnDeactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeactivateActionPerformed(evt);
            }
        });

        btnClose.setText("Atrás");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnReactivate.setBackground(new java.awt.Color(21, 128, 61));
        btnReactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnReactivate.setText("Reactivar");
        btnReactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReactivateActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 1008, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(172, 172, 172)
                .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 818, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(370, 370, 370)
                .addComponent(chkInactive, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 680, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(505, 505, 505)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 585, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(600, 600, 600)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 460, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrCustomers, javax.swing.GroupLayout.PREFERRED_SIZE, 800, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 368, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 800, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 368, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblCustomerData, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 50, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblIdentificationType, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(cmbIdentificationType, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblIdentificationNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(txtIdentificationNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(txtAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(lblStateTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(945, 945, 945)
                .addComponent(lblState, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1003, 1003, 1003)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1003, 1003, 1003)
                .addComponent(btnDeactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1078, 1078, 1078)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(830, 830, 830)
                .addComponent(btnReactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 576, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 572, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(chkInactive, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(114, 114, 114)
                .addComponent(scrCustomers, javax.swing.GroupLayout.PREFERRED_SIZE, 440, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 86, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(560, 560, 560)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 60, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblCustomerData, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(114, 114, 114)
                .addComponent(lblIdentificationType, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 500, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(114, 114, 114)
                .addComponent(cmbIdentificationType, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 500, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(148, 148, 148)
                .addComponent(lblIdentificationNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 466, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(148, 148, 148)
                .addComponent(txtIdentificationNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 466, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(182, 182, 182)
                .addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 432, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(182, 182, 182)
                .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 432, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(216, 216, 216)
                .addComponent(lblPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 398, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(216, 216, 216)
                .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 398, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(250, 250, 250)
                .addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 364, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(250, 250, 250)
                .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 364, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(284, 284, 284)
                .addComponent(lblAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 330, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(284, 284, 284)
                .addComponent(txtAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 330, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(318, 318, 318)
                .addComponent(lblStateTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 296, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(318, 318, 318)
                .addComponent(lblState, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 296, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(526, 526, 526)
                .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 84, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(526, 526, 526)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 84, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(562, 562, 562)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 48, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(562, 562, 562)
                .addComponent(btnDeactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 48, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(602, 602, 602)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 10, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(602, 602, 602)
                .addComponent(btnReactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 10, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        searchCustomers();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        searchCustomers();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllCustomers();
    }//GEN-LAST:event_btnShowAllActionPerformed

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        clearForm();
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        saveNewCustomer();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateCustomer();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnDeactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeactivateActionPerformed
        deactivateCustomer();
    }//GEN-LAST:event_btnDeactivateActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnReactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReactivateActionPerformed
        reactivateCustomer();
    }//GEN-LAST:event_btnReactivateActionPerformed

    /**
     * Identification and phone in JetBrains Mono; the inactive customers in gray.
     */
    private class CustomerRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            component.setFont(modelColumn == 0 || modelColumn == 3 ? SwingSupport.MONOSPACED_FONT : table.getFont());
            Customer customer = shownCustomers.get(table.convertRowIndexToModel(row));
            if (!isSelected) {
                component.setBackground(Color.WHITE);
                component.setForeground(customer.isActive() ? SwingSupport.INK : SwingSupport.LINE);
                if (modelColumn == 6) {
                    component.setForeground(customer.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
                }
            }
            return component;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnDeactivate;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnReactivate;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JCheckBox chkInactive;
    private javax.swing.JComboBox<String> cmbIdentificationType;
    private javax.swing.JLabel lblAddress;
    private javax.swing.JLabel lblCustomerData;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblIdentificationNumber;
    private javax.swing.JLabel lblIdentificationType;
    private javax.swing.JLabel lblLegend;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPhone;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblStateTitle;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JScrollPane scrCustomers;
    private javax.swing.JTable tblCustomers;
    private javax.swing.JTextField txtAddress;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtIdentificationNumber;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtPhone;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
