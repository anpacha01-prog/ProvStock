package ec.edu.espe.provstock.persistence;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.provstock.model.User;
import java.net.InetAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 * Collection "loginHistory" of MongoDB Atlas: one document for every attempt to log in,
 * correct or wrong. The owner can see who entered the program, when and from which of the
 * 4 workstations. If the database fails, the login still works: the error is only ignored.
 *
 * @author Andrés Pachacama, ByteWorks, @ESPE
 */
public class LoginHistoryRepository {

    public static final String COLLECTION = "loginHistory";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";

    private final MongoCollection<Document> history;

    public LoginHistoryRepository(MongoDbStore store) {
        this.history = store.getCollection(COLLECTION);
    }

    /**
     * Create: saves one login attempt.
     *
     * @param username the user name that was written
     * @param user the user that logged in, or null if the attempt was wrong
     */
    public void record(String username, User user) {
        Document document = new Document("username", username)
                .append("fullName", user == null ? "" : user.getFullName())
                .append("role", user == null ? "" : user.getRole().getName())
                .append("result", user == null ? FAILED : SUCCESS)
                .append("dateTime", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                .append("workstation", workstationName());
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

    private static String workstationName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
