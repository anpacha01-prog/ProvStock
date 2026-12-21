package ec.edu.espe.provstock.controller;

import java.util.Collection;
import java.util.function.ToIntFunction;

/**
 * Gives the numbers (id) of the new records. With the database the numbers come from the
 * collection "counters" (MongoIdGenerator), so two computers never get the same one; without
 * connection the next number is the biggest one in memory plus 1 (IN_MEMORY).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
@FunctionalInterface
public interface IdGenerator {

    IdGenerator IN_MEMORY = (sequence, highestUsed, count) -> highestUsed + 1;

    /**
     * Takes the next numbers of a sequence.
     *
     * @param sequence name of the sequence, the same as its collection (for example "sale")
     * @param highestUsed the biggest number that this computer knows
     * @param count how many numbers are needed
     * @return the first number; the others are the next ones
     */
    int reserve(String sequence, int highestUsed, int count);

    default int next(String sequence, int highestUsed) {
        return reserve(sequence, highestUsed, 1);
    }

    /**
     * @return the biggest number of the records, or 0 if there are no records
     */
    static <T> int highest(Collection<T> records, ToIntFunction<T> number) {
        return records.stream().mapToInt(number).max().orElse(0);
    }
}
