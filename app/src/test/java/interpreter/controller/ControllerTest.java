package interpreter.controller;

import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {
    @TempDir
    Path tmp;

    private Path log() {
        return tmp.resolve("log.txt");
    }

    private PrgState run(IStmt program) throws Exception {
        PrgState state = PrgState.of(program);
        new Controller(new Repository(state, log().toString()), false).allStep();   // display off
        return state;
    }

    @Test
    void example1PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void example2PrintsEighteen() throws Exception {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = tmp.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState state = run(Examples.fileExample(in.toString()));
        assertEquals(List.of(new IntValue(15), new IntValue(50)), state.getOut().toList());
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleWithEmptyFilePrintsZeros() throws Exception {
        Path in = tmp.resolve("test.in");
        Files.writeString(in, "");
        PrgState state = run(Examples.fileExample(in.toString()));
        assertEquals(List.of(new IntValue(0), new IntValue(0)), state.getOut().toList());
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void logFileContainsTheIdAndTheFiveSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(log());
        int id = log.indexOf("Id:"), a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
                c = log.indexOf("Out:"), d = log.indexOf("FileTable:"), e = log.indexOf("Heap:");
        assertTrue(0 == id && id < a && a < b && b < c && c < d && d < e);
    }

    @Test
    void example5PrintsFive() throws Exception {
        PrgState state = run(Examples.EX5);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(List.of(new IntValue(5)), state.getOut().toList());
    }

    // ----- A4 examples: the results of section 1.4 -----

    private static final IntType INT = new IntType();

    @Test
    void example6PrintsTheReferences() throws Exception {
        PrgState state = run(Examples.EX6);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(Map.of(1, new IntValue(20), 2, new RefValue(1, INT)), state.getHeap().getContent());
        assertEquals(Map.of("v", new RefValue(1, INT), "a", new RefValue(2, new RefType(INT))),
                state.getSymTable().toMap());
        assertEquals(List.of(new RefValue(1, INT), new RefValue(2, new RefType(INT))), state.getOut().toList());
    }

    @Test
    void example7ReadsThroughTheHeap() throws Exception {
        PrgState state = run(Examples.EX7);
        assertEquals(Map.of(1, new IntValue(20), 2, new RefValue(1, INT)), state.getHeap().getContent());
        assertEquals(Map.of("v", new RefValue(1, INT), "a", new RefValue(2, new RefType(INT))),
                state.getSymTable().toMap());
        assertEquals(List.of(new IntValue(20), new IntValue(25)), state.getOut().toList());
    }

    @Test
    void example8WritesTheHeap() throws Exception {
        PrgState state = run(Examples.EX8);
        assertEquals(Map.of(1, new IntValue(30)), state.getHeap().getContent());
        assertEquals(Map.of("v", new RefValue(1, INT)), state.getSymTable().toMap());
        assertEquals(List.of(new IntValue(20), new IntValue(35)), state.getOut().toList());
    }

    @Test
    void example9PrintsTwentyWithTheSafeCollector() throws Exception {
        PrgState state = run(Examples.EX9);
        assertEquals(List.of(new IntValue(20)), state.getOut().toList());
    }

    @Test
    void example10CountsDownWithWhile() throws Exception {
        PrgState state = run(Examples.EX10);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(List.of(new IntValue(4), new IntValue(3), new IntValue(2), new IntValue(1), new IntValue(0)),
                state.getOut().toList());
    }

    @Test
    void allStepLogsTheStateBeforeAndAfterEveryStep() throws Exception {
        run(Examples.EX1);                          // 5 steps
        String content = Files.readString(log());
        assertEquals(2 * 5, content.split("ExeStack:", -1).length - 1);

        List<String> lines = Files.readAllLines(log());
        int lastExeStack = lines.lastIndexOf("ExeStack:");
        assertEquals("SymTable:", lines.get(lastExeStack + 1));
        assertEquals(List.of("Out:", "2"), lines.subList(lines.lastIndexOf("Out:"), lines.lastIndexOf("Out:") + 2));
    }

    // ----- A5: several threads -----

    private static IStmt seq(IStmt... stmts) {
        IStmt result = stmts[stmts.length - 1];
        for (int i = stmts.length - 2; i >= 0; i--) result = new CompStmt(stmts[i], result);
        return result;
    }

    private static IStmt print(int n) {
        return new PrintStmt(new ValueExp(new IntValue(n)));
    }

    @Test
    void removeCompletedPrgKeepsOnlyTheRunningStates() throws Exception {
        PrgState running = PrgState.of(new NopStmt());
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();
        Controller controller = new Controller(new Repository(running, log().toString()), false);
        assertEquals(List.of(running), controller.removeCompletedPrg(List.of(completed, running)));
    }

    @Test
    void example11RunsTheForkedThread() throws Exception {
        PrgState main = PrgState.of(Examples.EX11);
        var repo = new Repository(main, log().toString());
        new Controller(repo, false).allStep();

        PrgState child = repo.getPrgList().getFirst();      // the main thread completes before the child
        assertNotEquals(main.getId(), child.getId());
        assertFalse(main.isNotCompleted());
        assertFalse(child.isNotCompleted());
        assertEquals(Map.of("v", new IntValue(10), "a", new RefValue(1, INT)), main.getSymTable().toMap());
        assertEquals(Map.of("v", new IntValue(32), "a", new RefValue(1, INT)), child.getSymTable().toMap());
        assertEquals(Map.of(1, new IntValue(30)), main.getHeap().getContent());
        // no two threads print in the same round, so the order is always the same
        assertEquals(List.of(new IntValue(10), new IntValue(30), new IntValue(32), new IntValue(30)),
                main.getOut().toList());

        String log = Files.readString(log());
        assertTrue(log.contains("Id: " + main.getId() + "\n"));
        assertTrue(log.contains("Id: " + child.getId() + "\n"));
    }

    @Test
    void allTheThreadsRunToTheEnd() throws Exception {
        // more threads than the executor has workers, one of them created by another fork
        PrgState state = run(seq(new ForkStmt(print(1)), new ForkStmt(print(2)),
                new ForkStmt(new ForkStmt(print(3))), print(4)));
        assertEquals(4, state.getOut().size());
        assertEquals(Set.of(new IntValue(1), new IntValue(2), new IntValue(3), new IntValue(4)),
                state.getOut().toList().stream().collect(Collectors.toSet()));     // in any order
    }

    @Test
    void anErrorInAForkedThreadIsReportedAsTheOriginalException() {
        IStmt program = seq(new ForkStmt(new AssignStmt("x", new ValueExp(new IntValue(1)))),
                new NopStmt(), new NopStmt());
        var ex = assertThrows(StatementException.class, () -> run(program));
        assertEquals("variable x was not declared", ex.getMessage());
    }

    @Test
    void aLocationReachableOnlyFromAChildThreadIsKept() throws Exception {
        // Ref int a; new(a, 1); fork(nop; nop; nop; print(rH(a))); new(a, 2); nop; nop; nop; nop
        // after new(a, 2), location 1 is referenced only by the SymTable of the child
        IStmt nop = new NopStmt();
        PrgState state = run(seq(new VarDeclStmt("a", new RefType(INT)),
                new NewStmt("a", new ValueExp(new IntValue(1))),
                new ForkStmt(seq(nop, nop, nop, new PrintStmt(new ReadHeapExp(new VarExp("a"))))),
                new NewStmt("a", new ValueExp(new IntValue(2))), nop, nop, nop, nop));
        assertEquals(List.of(new IntValue(1)), state.getOut().toList());
    }
}
