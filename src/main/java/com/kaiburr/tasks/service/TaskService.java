package com.kaiburr.tasks.service;

import com.kaiburr.tasks.core.CommandValidator;
import com.kaiburr.tasks.core.K8sPodRunner;
import com.kaiburr.tasks.model.Task;
import com.kaiburr.tasks.model.TaskExecution;
import com.kaiburr.tasks.repo.TaskRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository repo;
    private final CommandValidator validator;
    private final K8sPodRunner runner;

    public TaskService(TaskRepository repo, CommandValidator validator, K8sPodRunner runner) {
        this.repo = repo;
        this.validator = validator;
        this.runner = runner;
    }

    public List<Task> findAll() {
        return repo.findAll();
    }

    public Task getById(String id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "task not found"));
    }

    public List<Task> searchByName(String q) {
        List<Task> list = repo.findByNameContainingIgnoreCase(q);
        if (list == null || list.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "no tasks match: " + q);
        }
        return list;
    }

    public Task upsert(Task task) {
        validator.validate(task.getCommand());
        return repo.save(task);
    }

    public void delete(String id) {
        if (!repo.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "task not found");
        repo.deleteById(id);
    }

    public TaskExecution execute(String id, String overrideCommand) {
        Task task = getById(id);
        String toRun = (overrideCommand != null && !overrideCommand.isBlank()) ? overrideCommand : task.getCommand();
        validator.validate(toRun);
        try {
            K8sPodRunner.Result r = runner.run(toRun);
            TaskExecution te = new TaskExecution(r.startTime, r.endTime, r.output);
            task.getTaskExecutions().add(te);
            repo.save(task);
            return te;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "execution interrupted", e);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "failed to run command: " + e.getMessage(), e);
        }
    }
}
