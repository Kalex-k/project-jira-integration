package java.com.jira.integration.integration.jira.exception;

public class JiraApiException extends RuntimeException {
    
    public JiraApiException(String message) {
        super(message);
    }
    
    public JiraApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
