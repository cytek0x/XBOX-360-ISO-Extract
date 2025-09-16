package cytek.xbox360isoextract;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StreamGobbler implements Runnable {
    private final InputStream inputStream;
    private final Queue<String> logQueue;
    private final AtomicInteger filesCompletedCounter;
    private final AtomicInteger filePercentageCounter;
    private final Pattern percentagePattern = Pattern.compile("\\[(\\d{1,3})%]");

    public StreamGobbler(InputStream inputStream, Queue<String> logQueue, AtomicInteger filesCompletedCounter, AtomicInteger filePercentageCounter) {
        this.inputStream = inputStream;
        this.logQueue = logQueue;
        this.filesCompletedCounter = filesCompletedCounter;
        this.filePercentageCounter = filePercentageCounter;
    }

    @Override
    public void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            reader.lines().forEach(linea -> {
                logQueue.add(linea);
                Matcher matcher = percentagePattern.matcher(linea);

                if (matcher.find()) {
                    int percentage = Integer.parseInt(matcher.group(1));
                    filePercentageCounter.set(percentage);
                    if (percentage == 100) {
                        filesCompletedCounter.incrementAndGet();
                    }
                }else if (linea.contains("[OK]")) {
                    filesCompletedCounter.incrementAndGet();
                    filePercentageCounter.set(100);
                }

            });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}