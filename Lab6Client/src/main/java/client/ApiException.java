package client;

public class ApiException extends Exception {

    public enum ErrorType {
        CONNECTION_FAILED("Не удалось подключиться к серверу"),
        TIMEOUT("Превышено время ожидания ответа"),
        HTTP_ERROR("Ошибка сервера"),
        NOT_FOUND("Ресурс не найден"),
        CONFLICT("Конфликт данных"),
        UNPROCESSABLE("Невозможно обработать запрос"),
        INVALID_RESPONSE("Некорректный ответ от сервера"),
        UNKNOWN("Неизвестная ошибка");

        private final String description;

        ErrorType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    private final ErrorType errorType;
    private final int httpStatus;

    public ApiException(ErrorType errorType, String message) {
        super(message);
        this.errorType = errorType;
        this.httpStatus = 0;
    }

    public ApiException(ErrorType errorType, String message, int httpStatus) {
        super(message);
        this.errorType = errorType;
        this.httpStatus = httpStatus;
    }

    public ApiException(ErrorType errorType, String message, Throwable cause) {
        super(message, cause);
        this.errorType = errorType;
        this.httpStatus = 0;
    }

    public ErrorType getErrorType() {
        return errorType;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getUserFriendlyMessage() {
        return errorType.getDescription() + ": " + getMessage();
    }
}