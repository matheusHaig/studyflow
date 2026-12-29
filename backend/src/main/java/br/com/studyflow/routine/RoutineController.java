package br.com.studyflow.routine;

import br.com.studyflow.account.SessionAccount;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routine")
@Profile({"local", "prod"})
class RoutineController {
    private final RoutineStore store;

    RoutineController(RoutineStore store) {
        this.store = store;
    }

    @GetMapping
    Routine read(@AuthenticationPrincipal SessionAccount account) {
        return store.read(account.id());
    }

    @PutMapping
    Routine save(@AuthenticationPrincipal SessionAccount account, @Valid @RequestBody Routine routine) {
        return store.replace(account.id(), routine.chronological());
    }

    record Failure(String code) {}

    @ExceptionHandler({RoutineStore.InvalidSubject.class, IllegalArgumentException.class, HttpMessageNotReadableException.class,
            MethodArgumentNotValidException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Failure invalid() {
        return new Failure("invalid_routine");
    }

    @ExceptionHandler(RoutineStore.StaleRoutine.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Failure conflict() {
        return new Failure("stale_routine");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    Failure unavailable() {
        return new Failure("temporarily_unavailable");
    }
}
