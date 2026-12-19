import android.content.Context;
import com.etherealnymph.courseflow.Dates;
import com.etherealnymph.courseflow.Store;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;

/** Host JVM only. Compare identical query sequences, separate initial index cost. */
public final class AgendaBench {
    private static volatile long sink;

    private static long readWeek(Store store, LocalDate monday) {
        long result = 0;
        for (int d = 0; d < 7; d++) {
            for (Store.Todo t : store.todosOn(monday.plusDays(d))) result += t.dueAt;
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("courseflow-bench");
        try {
            Store store = Store.get(new Context(dir.toFile()));
            LocalDate monday = LocalDate.of(2026, 8, 31);
            store.data.todos.clear();
            for (int i = 0; i < 10000; i++) {
                Store.Todo t = new Store.Todo();
                t.title = "task " + i;
                t.id = "todo" + i;
                t.dueAt = Dates.at(monday.plusDays(i % 365), i % 24, i % 60);
                t.done = i % 3 == 0;
                store.data.todos.add(t);
            }
            long saveStart = System.nanoTime();
            store.save();
            long saveTime = System.nanoTime() - saveStart;
            long start = System.nanoTime();
            sink = readWeek(store, monday);
            long cold = System.nanoTime() - start;
            long[] samples = new long[151];
            long sum = 0;
            for (int i = -50; i < samples.length; i++) {
                LocalDate day = monday.plusWeeks(Math.floorMod(i, 52));
                start = System.nanoTime();
                sum += readWeek(store, day);
                if (i >= 0) samples[i] = System.nanoTime() - start;
            }
            sink = sum;
            Arrays.sort(samples);
            System.out.printf("first=%.3f ms median=%.3f us p95=%.3f us save=%.2f ms bytes=%d checksum=%d%n",
                    cold / 1e6, samples[75] / 1e3, samples[143] / 1e3, saveTime / 1e6,
                    Files.size(dir.resolve("courseflow.json")), sink);
        } finally {
            Files.deleteIfExists(dir.resolve("courseflow.json"));
            Files.deleteIfExists(dir);
        }
    }
}
