package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.IdentificationValidator;

/**
 * A person or organization that buys from the company (Table B1). (RF02)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class Customer {

    //short names of the values of IdentificationType
    public static final IdentificationType CEDULA = IdentificationType.CEDULA;
    public static final IdentificationType RUC = IdentificationType.RUC;
    public static final IdentificationType PASSPORT = IdentificationType.PASSPORT;

    //FR-02.6: the "Consumidor Final" uses this identification number
    public static final String FINAL_CONSUMER_ID = "9999999999999";

    private int id;
    private IdentificationType identificationType;
    private String identificationNumber;
    private String name;
    private String phone;
    private String email;
    private String address;
    private boolean active;

    public Customer(int id, IdentificationType identificationType, String identificationNumber, String name,
            String phone, String email, String address) {
        this.id = id;
        this.identificationType = identificationType;
        this.identificationNumber = identificationNumber;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.active = true;
    }

    public boolean validate() {
        return findDataError().isEmpty();
    }

    /**
     * @return the message of the first rule that the data breaks, or an empty text if it is valid
     */
    public String findDataError() {
        if (!validateIdentification()) {
            return "La identificación no es válida para el tipo "
                    + (identificationType == null ? "(sin tipo)" : identificationType.getLabel());
        }
        return IdentificationValidator.findContactError(name, phone, email);
    }

    public boolean validateIdentification() {
        if (isFinalConsumer()) {
            return true;
        }
        if (identificationType == null) {
            return false;
        }
        switch (identificationType) {
            case CEDULA:
                return IdentificationValidator.isValidCedula(identificationNumber);
            case RUC:
                return IdentificationValidator.isValidRuc(identificationNumber);
            default:
                return IdentificationValidator.isValidPassport(identificationNumber);
        }
    }

    public boolean isFinalConsumer() {
        return FINAL_CONSUMER_ID.equals(identificationNumber);
    }

    /**
     * Changes the contact data. The key (identificationNumber) never changes (BR-08).
     */
    public void update(String name, String phone, String email, String address) {
        if (isFinalConsumer()) {
            throw new IllegalStateException("El Consumidor Final no puede modificarse");
        }
        IdentificationValidator.checkContactData(name, phone, email);
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.address = address;
    }

    public void deactivate() {
        if (isFinalConsumer()) {
            throw new IllegalStateException("El Consumidor Final no puede desactivarse");
        }
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public boolean isActive() {
        return active;
    }

    public String getIdentification() {
        return identificationType + " " + identificationNumber;
    }

    @Override
    public String toString() {
        return "Customer{" + "id=" + id + ", identification=" + getIdentification() + ", name=" + name
                + ", phone=" + phone + ", email=" + email + ", address=" + address + ", active=" + active + '}';
    }

    /**
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * @param id the id to set
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * @return the identificationType
     */
    public IdentificationType getIdentificationType() {
        return identificationType;
    }

    /**
     * @return the identificationNumber
     */
    public String getIdentificationNumber() {
        return identificationNumber;
    }

    /**
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * @return the phone
     */
    public String getPhone() {
        return phone;
    }

    /**
     * @return the email
     */
    public String getEmail() {
        return email;
    }

    /**
     * @return the address
     */
    public String getAddress() {
        return address;
    }
}
