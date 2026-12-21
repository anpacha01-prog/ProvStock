package ec.edu.espe.provstock.model;

/**
 * Kind of identification of a customer (Table B1, note N2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public enum IdentificationType implements Labeled {

    CEDULA("Cédula"),
    RUC("RUC"),
    PASSPORT("Pasaporte");

    private final String label;

    IdentificationType(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() {
        return label;
    }
}
