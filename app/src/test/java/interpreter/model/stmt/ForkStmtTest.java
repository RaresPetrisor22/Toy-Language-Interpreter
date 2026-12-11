package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ForkStmtTest {
    private PrgState parent;

    @BeforeEach
    void setUp() throws MyException {
        parent = PrgState.of(new NopStmt());
        parent.getExeStack().pop();
        new VarDeclStmt("v", new IntType()).execute(parent);     // int v
    }

    private static IStmt assignV(int n) {
        return new AssignStmt("v", new ValueExp(new IntValue(n)));
    }

    private PrgState fork(IStmt body) throws MyException {
        return new ForkStmt(body).execute(parent).orElseThrow();
    }

    @Test
    void childGetsANewId() throws MyException {
        PrgState first = fork(new NopStmt());
        PrgState second = fork(new NopStmt());
        assertNotEquals(parent.getId(), first.getId());
        assertNotEquals(parent.getId(), second.getId());
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void childStackContainsOnlyTheForkedStatement() throws MyException {
        IStmt rest = new PrintStmt(new VarExp("v"));
        parent.getExeStack().push(rest);

        PrgState child = fork(assignV(32));

        assertEquals(List.of(assignV(32)), child.getExeStack().toList());
        assertEquals(List.of(rest), parent.getExeStack().toList());     // the parent goes on
    }

    @Test
    void heapFileTableAndOutAreShared() throws MyException {
        PrgState child = fork(new NopStmt());
        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getFileTable(), child.getFileTable());
        assertSame(parent.getOut(), child.getOut());
    }

    @Test
    void symTableIsACopy() throws MyException {
        assignV(10).execute(parent);
        PrgState child = fork(new NopStmt());
        assertNotSame(parent.getSymTable(), child.getSymTable());
        assertEquals(parent.getSymTable().toMap(), child.getSymTable().toMap());
    }

    @Test
    void changeOfAVariableInTheChildIsNotSeenByTheParent() throws MyException {
        PrgState child = fork(assignV(32));
        child.oneStep();
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void changeOfAVariableInTheParentIsNotSeenByTheChild() throws MyException {
        PrgState child = fork(new NopStmt());
        assignV(10).execute(parent);
        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test
    void heapWriteInTheChildIsSeenByTheParent() throws MyException {
        new VarDeclStmt("a", new RefType(new IntType())).execute(parent);
        new NewStmt("a", new ValueExp(new IntValue(22))).execute(parent);

        fork(new WriteHeapStmt("a", new ValueExp(new IntValue(30)))).oneStep();

        assertEquals(new IntValue(30), parent.getHeap().get(1));
    }

    @Test
    void forkOnlyCreatesTheChildWithoutRunningIt() throws MyException {
        PrgState child = fork(new PrintStmt(new VarExp("v")));
        assertTrue(child.isNotCompleted());
        assertEquals(0, parent.getOut().size());
    }

    @Test
    void forkInsideForkCreatesAGrandchild() throws MyException {
        PrgState child = fork(new ForkStmt(assignV(1)));
        PrgState grandchild = child.oneStep().orElseThrow();
        assertFalse(child.isNotCompleted());
        assertEquals(List.of(assignV(1)), grandchild.getExeStack().toList());
    }

    @Test
    void forkInsideIfIsReturnedByTheStepThatExecutesIt() throws MyException {
        IStmt fork = new ForkStmt(new NopStmt());
        parent.getExeStack().push(new IfStmt(new ValueExp(new BoolValue(true)), fork, new NopStmt()));

        assertEquals(Optional.empty(), parent.oneStep());     // the if only pushes the fork
        assertTrue(parent.oneStep().isPresent());             // the fork creates the thread
    }

    @Test
    void toStringShowsTheForkedStatement() {
        assertEquals("fork(v = 32)", new ForkStmt(assignV(32)).toString());
    }
}
