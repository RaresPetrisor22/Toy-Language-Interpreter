package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {
    @Test
    void idsAreDistinct() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void statesCreatedConcurrentlyGetDistinctIds() {
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 10_000; i++)
                executor.submit(() -> ids.add(PrgState.of(new NopStmt()).getId()));
        }   // waits for all the tasks
        assertEquals(10_000, ids.size());
    }

    @Test
    void isNotCompletedUntilTheStackIsEmpty() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepExecutesOnlyTheTopStatement() throws MyException {
        var print = new PrintStmt(new ValueExp(new IntValue(1)));
        PrgState state = PrgState.of(new CompStmt(print, new NopStmt()));

        assertEquals(Optional.empty(), state.oneStep());   // unpacks the compound statement
        assertEquals(0, state.getOut().size());

        assertEquals(Optional.empty(), state.oneStep());   // print(1)
        assertEquals(List.of(new IntValue(1)), state.getOut().toList());
        assertTrue(state.isNotCompleted());                // the nop is left
    }

    @Test
    void oneStepOnEmptyStackThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();   // executes the nop, leaving the stack empty
        var ex = assertThrows(StatementException.class, state::oneStep);
        assertEquals("program state stack is empty", ex.getMessage());
    }

    @Test
    void theIdIsPrintedFirst() {
        PrgState state = PrgState.of(new NopStmt());
        String firstLine = "Id: " + state.getId() + "\n";
        assertTrue(state.toString().startsWith(firstLine));
        assertTrue(state.toLogString().startsWith(firstLine));
    }
}
