package service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Queue;
import utility.FileStorageUtil;

/**
 * Background daemon-style worker thread that dispatches placement notifications
 * asynchronously using synchronized, wait(), and notifyAll().
 */
public class NotificationDispatcher implements Runnable {
    private static final String LOG_FILE = "notifications.log";
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Queue<String> pendingQueue = new LinkedList<>();
    private final Deque<String> recentHistory = new ArrayDeque<>();
    private boolean running = true;
    private Thread workerThread;

    public synchronized void start() {
        if (workerThread == null || !workerThread.isAlive()) {
            running = true;
            workerThread = new Thread(this, "NotificationDispatcher-Thread");
            workerThread.setDaemon(true);
            workerThread.start();
        }
    }

    /**
     * Adds a notification message to the thread-safe queue and wakes up the worker thread.
     */
    public synchronized void enqueue(String message) {
        String formatted = "[" + LocalDateTime.now().format(TS_FORMAT) + "] " + message;
        pendingQueue.offer(formatted);
        recentHistory.addLast(formatted);
        if (recentHistory.size() > 50) {
            recentHistory.removeFirst();
        }
        notifyAll();
    }

    /**
     * Returns recent notifications in reverse chronological order using ListIterator.
     */
    public synchronized List<String> getRecentNotificationsLatestFirst() {
        List<String> snapshot = new ArrayList<>(recentHistory);
        List<String> reversed = new ArrayList<>(snapshot.size());
        ListIterator<String> it = snapshot.listIterator(snapshot.size());
        while (it.hasPrevious()) {
            reversed.add(it.previous());
        }
        return reversed;
    }

    public synchronized void shutdown() {
        running = false;
        notifyAll();
    }

    @Override
    public void run() {
        while (true) {
            String nextMessage;
            synchronized (this) {
                while (pendingQueue.isEmpty() && running) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (!running && pendingQueue.isEmpty()) {
                    return;
                }
                nextMessage = pendingQueue.poll();
            }

            if (nextMessage != null) {
                try {
                    FileStorageUtil.appendLogLine(LOG_FILE, nextMessage);
                } catch (IOException e) {
                    System.err.println("[NotificationDispatcher] Could not write log: " + e.getMessage());
                }
            }
        }
    }
}
