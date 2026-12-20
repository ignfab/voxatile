package fr.ign.voxatile.core.utils.execution;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import fr.ign.voxatile.core.exceptions.GenerationFailedException;
import fr.ign.voxatile.core.utils.ActivityWatcher;

/**
 * A scheduler is a service managing execution of tasks.
 * It can perform parallel operations and ensure execution order between some tasks.
 * A context object of generic type T is passed to executed tasks.
 */
public class Scheduler implements Schedule {
    // An executor using a thread pool to run tasks
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final ActivityWatcher watcher = new ActivityWatcher(Duration.ofSeconds(10), Duration.ofSeconds(1), this::status);
    private final Map<String, ScheduledTask> tasks = new HashMap<>();
    // Object used for communication between the main thread and task threads.
    // .wait() / .notify() operations are performed on this object
    private final Object lock = new Object();

    /**
     * Schedules the task to be executed when all dependencies are finished.
     * If the task has no dependency, it will be executed at {@link #run(long, TimeUnit)}.
     *
     * @param task the task to be scheduled
     */
    public void schedule(ScheduledTask task) {
        if (tasks.containsKey(task.id()))
            throw new IllegalArgumentException("Task %s already scheduled".formatted(task.id()));
        tasks.put(task.id(), task);
    }

    /**
     * Starts this scheduler and waits for the completion of all tasks.
     * This method can be used multiple times meaning the same set of tasks can be re-executed.
     * When waiting for task completion, this thread is paused until all tasks are over, a single task fails, or the wait timed out.
     * Following an exception there is an attempt to interrupt underlying tasks.
     *
     * @param timeout the maximum amount of time before timing out
     * @param unit the unit of time for the timeout
     * @throws TaskFailedException if a task fails
     * @throws InterruptedException if the current thread was interrupted while waiting
     * @throws TimeoutException if the wait timed out
     * @throws GenerationFailedException for any other unexpected exceptions during execution
     */
    public void run(long timeout, TimeUnit unit) throws InterruptedException, TimeoutException, GenerationFailedException, TaskFailedException {
        tasks.values().forEach(ScheduledTask::reset);
        watcher.start();
        Future<Void> future = executor.submit(this::launchTasks);
        try {
            future.get(timeout, unit);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException re)
                throw re;
            if (e.getCause() instanceof TaskFailedException tfe)
                throw tfe;
            throw new GenerationFailedException(e.getCause());
        } finally {
            watcher.stop();
            // Attempt to interrupt any ongoing task in case of an error
            tasks.values().forEach(ScheduledTask::cancel);
        }
    }

    // The method submit() of ExecutorService can take either a Runnable or Callable as parameter.
    // Unlike Runnable, Callable can throw a checked exception, which is useful to easily propagate exceptions.
    // This method signature return type is a Void solely to conform with the Callable interface.
    private Void launchTasks() throws InterruptedException, TaskFailedException {
        while (true) {
            boolean hasRunningTasks = false;
            boolean hasWaitingTasks = false;
            boolean hasRemainingTasks = false;

            // There is a possibility that a task finishes before this thread has a chance to wait for notify()
            // The whole block is synchronized to prevent that
            synchronized (lock) {
                for (ScheduledTask task : tasks.values()) {
                    switch (task.state()) {
                        case FINISHED -> watcher.activity();
                        case FAILED -> throw task.error();
                        case WAITING -> {
                            hasRemainingTasks = true;
                            if (task.tryExecute(executor, lock)) {
                                watcher.activity();
                                hasRunningTasks = true;
                            } else
                                hasWaitingTasks = true;
                        }
                        case LAUNCHING, RUNNING -> {
                            hasRunningTasks = true;
                            hasRemainingTasks = true;
                        }
                    }
                }

                if (hasWaitingTasks && !hasRunningTasks)
                    throw new IllegalStateException("Deadlock detected: some tasks are waiting and can not be started");

                if (!hasRemainingTasks)
                    break;
                lock.wait();
            }
        }
        return null;
    }

    /**
     * Stops the underlying executor service.
     *
     * @see ExecutorService#shutdown()
     */
    public void shutdown() {
        watcher.close();
        executor.shutdown();
    }

    private ScheduledTask getTask(String id) {
        if (!tasks.containsKey(id))
            throw new IllegalArgumentException("Task %s doesn't exist".formatted(id));
        return tasks.get(id);
    }

    private String status() {
        return "Task(s) currently running: " + tasks.values().stream()
            .filter(task -> task.state() == ScheduledTaskState.RUNNING)
            .map(ScheduledTask::id)
            .collect(Collectors.joining(", "));
    }

    @Override
    public void addTask(String id, Task task) {
        schedule(new ScheduledTask(id, task));
    }

    @Override
    public void addDependency(String idTask, String idDependency) {
        getTask(idTask).addDependency(getTask(idDependency));
    }
}
