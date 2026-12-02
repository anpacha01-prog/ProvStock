package ec.edu.espe.provstock.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Argument object with the dates of a report (CC-03): the start and the end are checked
 * once and every report uses the same rule to know if a date is inside the period.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class Period {

    private final LocalDate startDate;
    private final LocalDate endDate;

    /**
     * @throws IllegalArgumentException if a date is missing or the start is after the end
     */
    public Period(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Debe ingresar la fecha de inicio y la fecha de fin");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha de fin");
        }
        this.startDate = startDate;
        this.endDate = endDate;
    }

    /**
     * @return true if the day is between the start and the end, both included
     */
    public boolean contains(LocalDate date) {
        return date != null && !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public boolean contains(LocalDateTime dateTime) {
        return dateTime != null && contains(dateTime.toLocalDate());
    }

    @Override
    public String toString() {
        return "Period{" + "startDate=" + startDate + ", endDate=" + endDate + '}';
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }
}
