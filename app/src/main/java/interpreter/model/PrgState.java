package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.adt.*;
import interpreter.model.stmt.IStmt;
import interpreter.model.value.IValue;
import interpreter.model.value.StringValue;

import java.io.BufferedReader;
import java.util.Optional;
import java.util.TreeMap;

public class PrgState {
    private static int nextId = 1;

    private final int id;
    private IStack<IStmt> exeStack;
    private IDictionary<String, IValue> symTable;
    private IList<IValue> out;
    private IDictionary<StringValue, BufferedReader> fileTable;
    private IHeap heap;
    private final IStmt originalProgram;

    public PrgState(IStack<IStmt> exeStack, IDictionary<String, IValue> symTable,
                    IList<IValue> out, IDictionary<StringValue, BufferedReader> fileTable,
                    IHeap heap, IStmt program) {
        this.id = newId();
        this.exeStack = exeStack;
        this.symTable = symTable;
        this.out = out;
        this.fileTable = fileTable;
        this.heap = heap;
        this.originalProgram = program;
        exeStack.push(program);
    }

    // synchronized: two threads may create program states at the same time
    private static synchronized int newId() { return nextId++; }

    // factory method
    public static PrgState of(IStmt program) {
        return new PrgState(new MyStack<>(), new MyDictionary<>(), new MyList<>(),
                new MyDictionary<>(), new MyHeap(), program);
    }

    public int getId() { return id; }
    public IStack<IStmt> getExeStack() { return exeStack; }
    public IDictionary<String, IValue> getSymTable() { return symTable; }
    public IList<IValue> getOut() { return out; }
    public IDictionary<StringValue, BufferedReader> getFileTable() { return fileTable; }
    public IHeap getHeap() { return heap; }
    public IStmt getOriginalProgram() { return originalProgram; }

    public void setExeStack(IStack<IStmt> exeStack) { this.exeStack = exeStack; }
    public void setSymTable(IDictionary<String, IValue> symTable) { this.symTable = symTable; }
    public void setOut(IList<IValue> out) { this.out = out; }
    public void setFileTable(IDictionary<StringValue, BufferedReader> fileTable) { this.fileTable = fileTable; }
    public void setHeap(IHeap heap) { this.heap = heap; }

    public boolean isNotCompleted() { return !exeStack.isEmpty(); }

    public Optional<PrgState> oneStep() throws MyException {
        if (exeStack.isEmpty()) throw new StatementException("program state stack is empty");
        IStmt crtStmt = exeStack.pop();
        return crtStmt.execute(this);
    }

    @Override
    public String toString() {
        return "Id: " + id + "\n"
                + "ExeStack: " + exeStack + "\n"
                + "SymTable: " + symTable + "\n"
                + "Out: " + out + "\n"
                + "Heap: " + heap + "\n";
    }

    public String toLogString() {
        var sb = new StringBuilder();
        sb.append("Id: ").append(id).append('\n');
        sb.append("ExeStack:\n");
        exeStack.toList().forEach(s -> sb.append(s).append('\n'));
        sb.append("SymTable:\n");
        symTable.toMap().forEach((k, v) ->
                sb.append(k).append(" --> ").append(v).append('\n'));
        sb.append("Out:\n");
        out.toList().forEach(v -> sb.append(v).append('\n'));
        sb.append("FileTable:\n");
        fileTable.toMap().keySet().forEach(f -> sb.append(f.val()).append('\n'));
        sb.append("Heap:\n");
        new TreeMap<>(heap.getContent()).forEach((address, v) ->
                sb.append(address).append(" --> ").append(v).append('\n'));
        return sb.toString();

    }
}