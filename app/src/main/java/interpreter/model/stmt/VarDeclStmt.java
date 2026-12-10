package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.type.IType;

import java.util.Optional;

public record VarDeclStmt(String name, IType type) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        if (state.getSymTable().isDefined(name))
            throw new StatementException("variable " + name + " is already declared");
        state.getSymTable().put(name, type.defaultValue());
        return Optional.empty();
    }

    @Override
    public String toString() {
        return type + " " + name;
    }
}