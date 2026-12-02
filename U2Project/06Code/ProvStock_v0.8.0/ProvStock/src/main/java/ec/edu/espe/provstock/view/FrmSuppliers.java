package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.model.Supplier;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * UC-14 Manage suppliers: CRUD of Supplier (supplier.json). The RUC is the key of the
 * supplier, so it can not be changed after the supplier is registered.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmSuppliers extends JDialog {

    private final AppContext context;
    private final PurchasingManager purchasingManager;
    private final List<Supplier> shownSuppliers = new ArrayList<>();
    private Supplier selectedSupplier;

    private JTextField txtSearch;
    private DefaultTableModel tblSuppliersModel;
    private JTable tblSuppliers;
    private JTextField txtRuc;
    private JTextField txtName;
    private JTextField txtContactPerson;
    private JTextField txtPhone;
    private JTextField txtEmail;
    private JTextField txtAddress;
    private JLabel lblState;
    private JButton btnSave;
    private JButton btnUpdate;
    private JButton btnDeactivate;

    public FrmSuppliers(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        this.purchasingManager = context.getPurchasingManager();
        initComponents();
        loadTable(purchasingManager.getAllSuppliers());
        clearForm();
    }

    private void initComponents() {
        setTitle("Gestionar proveedores");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnlHeader = SwingSupport.createHeader("Gestión de proveedores",
                "Registrar, buscar, actualizar y desactivar proveedores (supplier.json)");

        txtSearch = new JTextField(22);
        txtSearch.addActionListener(evt -> btnSearchActionPerformed());
        JButton btnSearch = SwingSupport.createPrimaryButton("Buscar");
        btnSearch.addActionListener(evt -> btnSearchActionPerformed());
        JButton btnShowAll = SwingSupport.createButton("Mostrar todos");
        btnShowAll.addActionListener(evt -> {
            txtSearch.setText("");
            loadTable(purchasingManager.getAllSuppliers());
        });
        JPanel pnlSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlSearch.add(new JLabel("RUC o nombre:"));
        pnlSearch.add(txtSearch);
        pnlSearch.add(btnSearch);
        pnlSearch.add(btnShowAll);

        tblSuppliersModel = SwingSupport.createTableModel("Id", "RUC", "Nombre", "Contacto", "Teléfono", "Correo",
                "Estado");
        tblSuppliers = SwingSupport.createTable(tblSuppliersModel);
        SwingSupport.setColumnWidths(tblSuppliers, 35, 110, 200, 130, 90, 170, 60);
        tblSuppliers.getSelectionModel().addListSelectionListener(evt -> {
            int row = SwingSupport.selectedModelRow(tblSuppliers);
            if (!evt.getValueIsAdjusting() && row >= 0) {
                showSupplier(shownSuppliers.get(row));
            }
        });

        JPanel pnlTable = new JPanel(new BorderLayout());
        pnlTable.add(pnlSearch, BorderLayout.NORTH);
        pnlTable.add(SwingSupport.scroll(tblSuppliers, 640, 330), BorderLayout.CENTER);

        txtRuc = new JTextField(16);
        txtName = new JTextField(16);
        txtContactPerson = new JTextField(16);
        txtPhone = new JTextField(16);
        txtEmail = new JTextField(16);
        txtAddress = new JTextField(16);
        lblState = new JLabel(" ");
        lblState.setFont(SwingSupport.LABEL_FONT);

        JPanel pnlForm = SwingSupport.createSection("Datos del proveedor");
        SwingSupport.addRow(pnlForm, 0, "RUC:", txtRuc);
        SwingSupport.addRow(pnlForm, 1, "Nombre o razón social:", txtName);
        SwingSupport.addRow(pnlForm, 2, "Persona de contacto:", txtContactPerson);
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

        JPanel pnlRight = new JPanel(new BorderLayout(0, 8));
        pnlRight.add(pnlForm, BorderLayout.CENTER);
        pnlRight.add(pnlButtons, BorderLayout.SOUTH);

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

    private void btnSearchActionPerformed() {
        String text = txtSearch.getText().trim().toLowerCase();
        List<Supplier> found = new ArrayList<>();
        for (Supplier supplier : purchasingManager.getAllSuppliers()) {
            if (supplier.getRuc().contains(text) || supplier.getName().toLowerCase().contains(text)) {
                found.add(supplier);
            }
        }
        loadTable(found);
        if (found.isEmpty()) {
            SwingSupport.showInfo(this, "No se encontraron proveedores.");
        }
    }

    private void loadTable(List<Supplier> suppliers) {
        shownSuppliers.clear();
        shownSuppliers.addAll(suppliers);
        tblSuppliersModel.setRowCount(0);
        for (Supplier supplier : suppliers) {
            tblSuppliersModel.addRow(new Object[]{supplier.getId(), supplier.getRuc(), supplier.getName(),
                supplier.getContactPerson(), supplier.getPhone(), supplier.getEmail(),
                supplier.isActive() ? "Activo" : "Inactivo"});
        }
    }

    private void showSupplier(Supplier supplier) {
        selectedSupplier = supplier;
        txtRuc.setText(supplier.getRuc());
        txtRuc.setEditable(false);
        txtName.setText(supplier.getName());
        txtContactPerson.setText(supplier.getContactPerson());
        txtPhone.setText(supplier.getPhone());
        txtEmail.setText(supplier.getEmail());
        txtAddress.setText(supplier.getAddress());
        lblState.setText(supplier.isActive() ? "Activo" : "Inactivo");
        lblState.setForeground(supplier.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(supplier.isActive());
        btnDeactivate.setEnabled(supplier.isActive());
    }

    private void clearForm() {
        selectedSupplier = null;
        tblSuppliers.clearSelection();
        for (JTextField field : new JTextField[]{txtRuc, txtName, txtContactPerson, txtPhone, txtEmail, txtAddress}) {
            field.setText("");
        }
        txtRuc.setEditable(true);
        lblState.setText("Nuevo proveedor");
        lblState.setForeground(SwingSupport.PRIMARY);
        btnSave.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDeactivate.setEnabled(false);
        txtRuc.requestFocusInWindow();
    }

    private void btnSaveActionPerformed() {
        Supplier[] created = new Supplier[1];
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            Supplier supplier = new Supplier(0, SwingSupport.required(txtRuc.getText(), "RUC"),
                    SwingSupport.required(txtName.getText(), "Nombre"),
                    SwingSupport.optional(txtContactPerson.getText()), SwingSupport.optional(txtPhone.getText()),
                    SwingSupport.optional(txtEmail.getText()), SwingSupport.optional(txtAddress.getText()));
            //the rules (RUC, e-mail, phone) are checked by PurchasingManager
            purchasingManager.registerSupplier(supplier);
            created[0] = supplier;
        });
        if (done) {
            SwingSupport.showInfo(this, "Proveedor registrado con id " + created[0].getId() + ".");
            loadTable(purchasingManager.getAllSuppliers());
            clearForm();
        }
    }

    private void btnUpdateActionPerformed() {
        Supplier supplier = selectedSupplier;
        if (supplier == null) {
            SwingSupport.showError(this, "Seleccione un proveedor de la tabla.");
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            supplier.update(SwingSupport.required(txtName.getText(), "Nombre"),
                    SwingSupport.optional(txtPhone.getText()), SwingSupport.optional(txtEmail.getText()),
                    SwingSupport.optional(txtAddress.getText()));
            supplier.setContactPerson(SwingSupport.optional(txtContactPerson.getText()));
            purchasingManager.updateSupplier(supplier);
        });
        if (done) {
            SwingSupport.showInfo(this, "Proveedor actualizado.");
        }
        loadTable(purchasingManager.getAllSuppliers());
        clearForm();
    }

    private void btnDeactivateActionPerformed() {
        Supplier supplier = selectedSupplier;
        if (supplier == null || !SwingSupport.confirm(this, "¿Desactivar a " + supplier.getName() + "?")) {
            return;
        }
        if (SwingSupport.runAndSave(this, context, () -> purchasingManager.deactivateSupplier(supplier))) {
            SwingSupport.showInfo(this, "Proveedor desactivado.");
            loadTable(purchasingManager.getAllSuppliers());
            clearForm();
        }
    }
}
