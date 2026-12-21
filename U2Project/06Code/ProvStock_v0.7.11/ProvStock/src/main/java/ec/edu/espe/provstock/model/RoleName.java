package ec.edu.espe.provstock.model;

/**
 * The names of the fixed roles (FR-01.1, note N2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public enum RoleName implements Labeled {

    SALESPERSON("Vendedor"),
    WAREHOUSE_CLERK("Bodeguero"),
    OWNER("Propietario");

    private final String label;

    RoleName(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() {
        return label;
    }
}
