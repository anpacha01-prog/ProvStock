package ec.edu.espe.provstock.model;

import java.math.BigDecimal;

/**
 * General values of the business that the owner can change. Now there is only one: the VAT rate
 * of the new sales. It is the single document of the collection "settings". (RF04)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class Settings {

    public static final BigDecimal DEFAULT_VAT_RATE = new BigDecimal("0.15");

    private BigDecimal vatRate;

    public Settings() {
        this(DEFAULT_VAT_RATE);
    }

    public Settings(BigDecimal vatRate) {
        this.vatRate = vatRate;
    }

    /**
     * @throws IllegalArgumentException if the rate is not between 0 and 0.99
     */
    public static void checkVatRate(BigDecimal rate) {
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException("La tasa de IVA debe estar entre 0% y 99%");
        }
    }

    public BigDecimal getVatRate() {
        return vatRate;
    }

    public void setVatRate(BigDecimal vatRate) {
        checkVatRate(vatRate);
        this.vatRate = vatRate;
    }

    @Override
    public String toString() {
        return "Settings{" + "vatRate=" + vatRate + '}';
    }
}
