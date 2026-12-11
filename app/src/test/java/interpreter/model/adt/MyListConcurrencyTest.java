package interpreter.model.adt;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class MyListConcurrencyTest {
    private static final int N = 10_000;

    @Test
    void concurrentAddsLoseNoValue() {
        IList<Integer> list = new MyList<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < N; i++) {
                int value = i;
                executor.submit(() -> list.add(value));
            }
        }   // waits for all the tasks
        assertEquals(N, list.size());
        assertEquals(N, list.toList().stream().distinct().count());
    }
}
