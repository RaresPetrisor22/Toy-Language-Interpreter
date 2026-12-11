package interpreter.repository;

import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {
    @TempDir
    Path tmp;

    @Test
    void initiallyHoldsOnlyTheMainProgram() {
        PrgState state = PrgState.of(new NopStmt());
        IRepository repo = new Repository(state, tmp.resolve("log.txt").toString());
        assertEquals(List.of(state), repo.getPrgList());
    }

    @Test
    void setPrgListReplacesTheList() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());
        IRepository repo = new Repository(PrgState.of(new NopStmt()), tmp.resolve("log.txt").toString());

        repo.setPrgList(List.of(first, second));

        assertEquals(List.of(first, second), repo.getPrgList());
    }

    @Test
    void changingTheReturnedListDoesNotChangeTheRepository() {
        PrgState state = PrgState.of(new NopStmt());
        IRepository repo = new Repository(state, tmp.resolve("log.txt").toString());

        repo.getPrgList().clear();

        assertEquals(List.of(state), repo.getPrgList());
    }

    @Test
    void changingTheListGivenToSetPrgListDoesNotChangeTheRepository() {
        PrgState state = PrgState.of(new NopStmt());
        IRepository repo = new Repository(state, tmp.resolve("log.txt").toString());
        List<PrgState> list = new ArrayList<>(List.of(state));

        repo.setPrgList(list);
        list.clear();

        assertEquals(List.of(state), repo.getPrgList());
    }

    @Test
    void logsTheGivenState() throws MyException, IOException {
        PrgState main = PrgState.of(new NopStmt());
        PrgState other = PrgState.of(new NopStmt());
        Path log = tmp.resolve("log.txt");

        new Repository(main, log.toString()).logPrgStateExec(other);

        assertEquals("Id: " + other.getId(), Files.readAllLines(log).getFirst());
    }

    @Test
    void logContainsTheIdAndTheFiveSections() throws MyException, IOException {
        PrgState state = PrgState.of(new PrintStmt(new VarExp("a")));
        state.getSymTable().put("a", new IntValue(5));
        state.getOut().add(new IntValue(7));
        state.getFileTable().put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        state.getHeap().allocate(new IntValue(20));
        state.getHeap().allocate(new RefValue(1, new IntType()));
        Path log = tmp.resolve("log.txt");

        new Repository(state, log.toString()).logPrgStateExec(state);

        assertEquals(List.of(
                "Id: " + state.getId(),
                "ExeStack:", "print(a)",
                "SymTable:", "a --> 5",
                "Out:", "7",
                "FileTable:", "test.in",
                "Heap:", "1 --> 20", "2 --> (1, int)",
                ""), Files.readAllLines(log));
    }

    @Test
    void logAppendsToExistingFile() throws MyException, IOException {
        Path log = tmp.resolve("log.txt");
        Files.writeString(log, "old\n");
        PrgState state = PrgState.of(new NopStmt());
        IRepository repo = new Repository(state, log.toString());

        repo.logPrgStateExec(state);
        repo.logPrgStateExec(state);

        String content = Files.readString(log);
        assertTrue(content.startsWith("old\n"));
        assertEquals(2, content.split("ExeStack:", -1).length - 1);
    }

    @Test
    void unwritableLogPathThrows() {
        PrgState state = PrgState.of(new NopStmt());
        IRepository repo = new Repository(state, tmp.toString());
        var ex = assertThrows(RepositoryException.class, () -> repo.logPrgStateExec(state));
        assertTrue(ex.getMessage().startsWith("cannot write the log file " + tmp + ": "), ex.getMessage());
    }
}
