package WareHouse;

import org.springframework.http.HttpStatus;

public class PartyExceptions extends RuntimeException {

    public enum ErrorCode {
        NOT_FOUND("Партия не найдена", HttpStatus.NOT_FOUND),
        DUPLICATE("Дубликат ключа", HttpStatus.CONFLICT),
        NOT_EDITABLE("Попытка изменить read-only запись", HttpStatus.UNPROCESSABLE_ENTITY),
        VALIDATION_ERROR("Ошибка валидации", HttpStatus.BAD_REQUEST);

        private final String defaultTitle;
        private final HttpStatus httpStatus;

        ErrorCode(String defaultTitle, HttpStatus httpStatus) {
            this.defaultTitle = defaultTitle;
            this.httpStatus = httpStatus;
        }

        public String getDefaultTitle() {
            return defaultTitle;
        }

        public HttpStatus getHttpStatus() {
            return httpStatus;
        }
    }

    private final ErrorCode errorCode;

    public PartyExceptions(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}