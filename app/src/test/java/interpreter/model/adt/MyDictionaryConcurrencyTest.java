package interpreter.model.adt;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class MyDictionaryConcurrencyTest {
    private static final int N = 10_000;

    @Test
    void concurrentPutsLoseNoEntry() {
        IDictionary<Integer, Integer> dict = new MyDictionary<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < N; i++) {
                int key = i;
                executor.submit(() -> dict.put(key, key));
            }
        }   // waits for all the tasks
        assertEquals(N, dict.toMap().size());
    }
}
