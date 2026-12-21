package ec.edu.espe.provstock.model;

import java.time.LocalDateTime;

/**
 * One attempt to log in, correct or wrong. Each attempt is a document of the collection
 * "loginHistory". (RF01)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class LoginAttempt {

    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";

    private final String username;
    private final String fullName;
    private final String role;
    private final String result;
    private final LocalDateTime dateTime;
    private final String workstation;

    /**
     * @param username the user name that was written
     * @param user the user that logged in, or null if the attempt was wrong
     * @param workstation the name of the computer
     */
    public LoginAttempt(String username, User user, String workstation) {
        this.username = username;
        this.fullName = user == null ? "" : user.getFullName();
        this.role = user == null ? "" : user.getRole().getName().name();
        this.result = user == null ? FAILED : SUCCESS;
        this.dateTime = LocalDateTime.now();
        this.workstation = workstation;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public String getResult() {
        return result;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getWorkstation() {
        return workstation;
    }

    @Override
    public String toString() {
        return "LoginAttempt{" + "username=" + username + ", result=" + result + ", dateTime=" + dateTime
                + ", workstation=" + workstation + '}';
    }
}
