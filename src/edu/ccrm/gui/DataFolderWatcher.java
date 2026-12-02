package edu.ccrm.gui;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Watches the data folder with the NIO.2 {@link WatchService} and reports CSV files that were
 * created, modified or deleted by another program. Bursts of events (editors often write a file
 * several times) are coalesced, and the callback always runs on the Swing event thread.
 */
public final class DataFolderWatcher implements AutoCloseable {

    private final Path directory;
    private final Consumer<Set<String>> onChange;
    private final Set<String> pending = new LinkedHashSet<>();
    private final Timer debounce;
    private WatchService watchService;
    private Thread thread;

    public DataFolderWatcher(Path directory, Consumer<Set<String>> onChange) {
        this.directory = directory;
        this.onChange = onChange;
        this.debounce = new Timer(700, e -> flush());
        this.debounce.setRepeats(false);
    }

    public void start() throws IOException {
        watchService = FileSystems.getDefault().newWatchService();
        directory.register(watchService,
                StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_MODIFY,
                StandardWatchEventKinds.ENTRY_DELETE);
        thread = new Thread(this::loop, "ccrm-data-watcher");
        thread.setDaemon(true);
        thread.start();
    }

    public boolean isRunning() {
        return thread != null && thread.isAlive();
    }

    private void loop() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                WatchKey key = watchService.take();
                for (WatchEvent<?> event : key.pollEvents()) {
                    if (event.kind() == StandardWatchEventKinds.OVERFLOW) {
                        continue;
                    }
                    String name = String.valueOf(event.context());
                    if (name.toLowerCase().endsWith(".csv")) {
                        SwingUtilities.invokeLater(() -> {
                            pending.add(name);
                            debounce.restart();
                        });
                    }
                }
                if (!key.reset()) {
                    break; // directory no longer accessible
                }
            }
        } catch (InterruptedException | ClosedWatchServiceException e) {
            // shutting down
        }
    }

    private void flush() {
        if (pending.isEmpty()) {
            return;
        }
        Set<String> changed = new LinkedHashSet<>(pending);
        pending.clear();
        onChange.accept(changed);
    }

    @Override
    public void close() {
        debounce.stop();
        if (thread != null) {
            thread.interrupt();
        }
        if (watchService != null) {
            try {
                watchService.close();
            } catch (IOException ignored) {
                // nothing useful to do
            }
        }
    }
}
