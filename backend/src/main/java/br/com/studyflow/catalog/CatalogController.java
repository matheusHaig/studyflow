package br.com.studyflow.catalog;

import java.util.List;

import br.com.studyflow.account.SessionAccount;
import br.com.studyflow.catalog.CatalogItem.ItemView;
import com.fasterxml.jackson.annotation.JsonCreator;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.JsonNode;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@RestController
@RequestMapping("/api/catalog/subjects")
@Profile({"local", "prod"})
class CatalogController {
    private final CatalogService catalog;

    CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    record Change(String name) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        static Change read(JsonNode body) {
            if (!body.isObject() || body.size() > 1 || (body.size() == 1 && !body.has("name"))) {
                throw new IllegalArgumentException("Unexpected catalog fields");
            }
            var name = body.path("name");
            return new Change(name.isString() ? name.stringValue() : null);
        }
    }

    record Failure(String code) {}

    @GetMapping
    List<SubjectSummary> subjects(@AuthenticationPrincipal SessionAccount account) {
        return catalog.subjects(account.id());
    }

    @GetMapping("/{subjectId}/topics")
    List<ItemView> topics(@AuthenticationPrincipal SessionAccount account, @PathVariable long subjectId) {
        return catalog.topics(account.id(), subjectId);
    }

    @PostMapping
    @ResponseStatus(CREATED)
    ItemView createSubject(@AuthenticationPrincipal SessionAccount account, @RequestBody Change input) {
        return catalog.createSubject(account.id(), input.name());
    }

    @PostMapping("/{subjectId}/topics")
    @ResponseStatus(CREATED)
    ItemView createTopic(@AuthenticationPrincipal SessionAccount account, @PathVariable long subjectId,
                         @RequestBody Change input) {
        return catalog.createTopic(account.id(), subjectId, input.name());
    }

    @PatchMapping("/{subjectId}")
    ItemView renameSubject(@AuthenticationPrincipal SessionAccount account, @PathVariable long subjectId,
                           @RequestBody Change input) {
        return catalog.renameSubject(account.id(), subjectId, input.name());
    }

    @PatchMapping("/{subjectId}/topics/{topicId}")
    ItemView renameTopic(@AuthenticationPrincipal SessionAccount account, @PathVariable long subjectId,
                         @PathVariable long topicId, @RequestBody Change input) {
        return catalog.renameTopic(account.id(), subjectId, topicId, input.name());
    }

    @ExceptionHandler(CatalogError.class)
    ResponseEntity<Failure> catalogError(CatalogError error) {
        return ResponseEntity.status(error.status).body(new Failure(error.getMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(BAD_REQUEST)
    Failure invalidInput() {
        return new Failure("invalid_input");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<Failure> storageFailure(RuntimeException error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && ("subject_private_name".equals(violation.getConstraintName())
                    || "topic_private_name".equals(violation.getConstraintName()))) {
                return catalogError(CatalogError.duplicate());
            }
        }
        return ResponseEntity.status(SERVICE_UNAVAILABLE).body(new Failure("temporarily_unavailable"));
    }
}
