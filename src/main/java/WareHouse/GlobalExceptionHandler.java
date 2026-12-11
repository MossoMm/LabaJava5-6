package WareHouse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PartyExceptions.class)
    public ProblemDetail handlePartyExceptionss(PartyExceptions ex) {
        PartyExceptions.ErrorCode errorCode = ex.getErrorCode();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                errorCode.getHttpStatus(),
                ex.getMessage()
        );
        pd.setTitle(errorCode.getDefaultTitle());
        pd.setProperty("timestamp", Instant.now());
        pd.setProperty("errorCode", errorCode.name());
        return pd;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneral(Exception ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()
        );
        pd.setTitle("Общая ошибка");
        pd.setProperty("timestamp", Instant.now());
        return pd;
    }
}