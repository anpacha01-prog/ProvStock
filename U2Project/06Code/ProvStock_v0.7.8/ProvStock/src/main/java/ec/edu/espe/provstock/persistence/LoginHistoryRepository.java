package ec.edu.espe.provstock.persistence;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.provstock.model.LoginAttempt;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 * Collection "loginHistory" of MongoDB Atlas: one document for every LoginAttempt, correct or
 * wrong. The owner can see who entered the program, when and from which computer. If the
 * database fails, the login still works: the error is only ignored.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class LoginHistoryRepository {

    public static final String COLLECTION = "loginHistory";

    private final MongoCollection<Document> history;

    public LoginHistoryRepository(MongoDbStore store) {
        this.history = store.getCollection(COLLECTION);
    }

    /**
     * Create: saves one login attempt.
     */
    public void record(LoginAttempt attempt) {
        Document document = new Document("username", attempt.getUsername())
                .append("fullName", attempt.getFullName())
                .append("role", attempt.getRole())
                .append("result", attempt.getResult())
                .append("dateTime", attempt.getDateTime().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                .append("workstation", attempt.getWorkstation());
        try {
            history.insertOne(document);
        } catch (MongoException e) {
            System.err.println("loginHistory: " + e.getMessage());
        }
    }

    /**
     * Read: the last logins, newest first.
     *
     * @param limit how many documents to return
     * @return the documents without the "_id" of MongoDB
     */
    public List<Document> findLast(int limit) {
        List<Document> result = new ArrayList<>();
        for (Document document : history.find().sort(Sorts.descending("dateTime")).limit(limit)) {
            document.remove("_id");
            result.add(document);
        }
        return result;
    }
}
