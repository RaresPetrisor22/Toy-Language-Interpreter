package interpreter.model.adt;

import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class MyHeapConcurrencyTest {
    private static final int N = 10_000;

    @Test
    void concurrentAllocationsGetDistinctAddresses() {
        IHeap heap = new MyHeap();
        Set<Integer> addresses = ConcurrentHashMap.newKeySet();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < N; i++) {
                var value = new IntValue(i);
                executor.submit(() -> addresses.add(heap.allocate(value)));
            }
        }   // waits for all the tasks
        assertEquals(N, addresses.size());             // no address was given twice
        assertEquals(N, heap.getContent().size());     // no allocation is lost
    }
}
