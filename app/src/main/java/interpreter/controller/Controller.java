package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.IHeap;
import interpreter.repository.IRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static interpreter.controller.GarbageCollector.getAddrFromSymTable;
import static interpreter.controller.GarbageCollector.safeGarbageCollector;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;
    private ExecutorService executor;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    /** Runs the program in rounds, until all its threads have completed. */
    public void allStep() throws MyException, InterruptedException {
        executor = Executors.newFixedThreadPool(2);
        try {
            List<PrgState> prgList = removeCompletedPrg(repo.getPrgList());
            prgList.forEach(this::display);                 // the initial state
            while (!prgList.isEmpty()) {
                collectGarbage(prgList);                    // no worker thread is running now
                oneStepForAllPrg(prgList);
                prgList = removeCompletedPrg(repo.getPrgList());
            }
        } finally {
            executor.shutdownNow();                         // also after an error
        }
    }

    List<PrgState> removeCompletedPrg(List<PrgState> inPrgList) {
        return inPrgList.stream()
                .filter(PrgState::isNotCompleted)
                .collect(Collectors.toList());              // a mutable list
    }

    /** One round: executes one step of every thread, in parallel. */
    private void oneStepForAllPrg(List<PrgState> prgList) throws MyException, InterruptedException {
        for (PrgState prg : prgList) repo.logPrgStateExec(prg);     // before the step

        List<Callable<Optional<PrgState>>> callList = prgList.stream()
                .map(p -> (Callable<Optional<PrgState>>) p::oneStep)
                .toList();

        List<PrgState> newPrgList = new ArrayList<>();
        for (Future<Optional<PrgState>> future : executor.invokeAll(callList)) {
            try {
                future.get().ifPresent(newPrgList::add);    // a new thread?
            } catch (ExecutionException e) {                // a statement failed
                if (e.getCause() instanceof MyException me) throw me;
                throw new MyException("unexpected error: " + e.getCause());
            }
        }
        prgList.addAll(newPrgList);                         // the new threads start in the next round

        for (PrgState prg : prgList) {
            repo.logPrgStateExec(prg);                      // after the step
            display(prg);
        }
        repo.setPrgList(prgList);
    }

    /** Keeps the heap locations reachable from the SymTable of any thread. */
    private void collectGarbage(List<PrgState> prgList) {
        Set<Integer> roots = getAddrFromSymTable(prgList.stream()
                .flatMap(p -> p.getSymTable().toMap().values().stream())
                .toList());                                 // the values of ALL SymTables
        IHeap heap = prgList.getFirst().getHeap();          // shared by all threads
        heap.setContent(safeGarbageCollector(roots, heap.getContent()));
    }

    private void display(PrgState prg) {
        if (displayFlag) System.out.println(prg);
    }
}
