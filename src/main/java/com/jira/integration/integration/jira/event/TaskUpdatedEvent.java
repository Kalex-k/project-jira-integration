package java.com.jira.integration.integration.jira.event;

import java.com.jira.integration.model.Task;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class TaskUpdatedEvent extends ApplicationEvent {
    private final Task task;
    private final String jiraIssueKey;
    
    public TaskUpdatedEvent(Object source, Task task, String jiraIssueKey) {
        super(source);
        this.task = task;
        this.jiraIssueKey = jiraIssueKey;
    }
}
