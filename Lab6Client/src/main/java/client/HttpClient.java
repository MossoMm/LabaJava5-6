package client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dto.PartyDto;
import dto.SnapshotDto;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

public class HttpClient implements ApiClient {
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public HttpClientPartyApiClient(String baseUrl) {
        this.baseUrl = baseUrl;
        // Клиент создаётся один раз (требование гиста)
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        // Jackson для парсинга JSON (ссылка из гиста: Jenkov — Jackson ObjectMapper)
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public List<PartyDto> findAll() throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        return parseJsonList(response.body());
    }

    @Override
    public Optional<PartyDto> findByKey(String article) throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties/" + article))
                .GET()
                .build();

        try {
            HttpResponse<String> response = sendRequest(request);
            return Optional.of(parseJson(response.body(), PartyDto.class));
        } catch (ApiException e) {
            if (e.getHttpStatus() == 404) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public PartyDto create(PartyDto dto) throws ApiException {
        String json = toJson(dto);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);
        return parseJson(response.body(), PartyDto.class);
    }

    @Override
    public PartyDto update(String article, PartyDto dto) throws ApiException {
        String json = toJson(dto);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties/" + article))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);
        return parseJson(response.body(), PartyDto.class);
    }

    @Override
    public void delete(String article) throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties/" + article))
                .DELETE()
                .build();

        sendRequest(request);
    }

    @Override
    public List<PartyDto> getRange(String from, String to) throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties/range?from=" + from + "&to=" + to))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        return parseJsonList(response.body());
    }

    @Override
    public byte[] export(String format) throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/export?format=" + format))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<byte[]> response = sendRequestBytes(request);
        return response.body();
    }

    @Override
    public void importData(String format, byte[] data) throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/import?format=" + format))
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofByteArray(data))
                .build();

        sendRequest(request);
    }

    @Override
    public SnapshotDto getSnapshot() throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/parties/snapshot"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        return parseJson(response.body(), SnapshotDto.class);
    }

    /**
     * Отправка запроса с обработкой всех типов сетевых ошибок.
     * Требование гиста (Максимум): "Обработка сетевых ошибок."
     */
    private HttpResponse<String> sendRequest(HttpRequest request) throws ApiException {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            checkHttpStatus(response);
            return response;
        } catch (HttpConnectTimeoutException e) {
            throw new ApiException(ApiException.ErrorType.TIMEOUT,
                    "Сервер не отвечает слишком долго", e);
        } catch (HttpTimeoutException e) {
            throw new ApiException(ApiException.ErrorType.TIMEOUT,
                    "Превышено время ожидания ответа", e);
        } catch (ConnectException e) {
            throw new ApiException(ApiException.ErrorType.CONNECTION_FAILED,
                    "Не удалось подключиться к серверу. Проверьте, запущен ли сервер на " + baseUrl, e);
        } catch (IOException e) {
            throw new ApiException(ApiException.ErrorType.CONNECTION_FAILED,
                    "Ошибка соединения: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(ApiException.ErrorType.UNKNOWN,
                    "Запрос был прерван", e);
        }
    }

    private HttpResponse<byte[]> sendRequestBytes(HttpRequest request) throws ApiException {
        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            checkHttpStatus(response);
            return response;
        } catch (HttpConnectTimeoutException | HttpTimeoutException e) {
            throw new ApiException(ApiException.ErrorType.TIMEOUT,
                    "Превышено время ожидания ответа", e);
        } catch (ConnectException e) {
            throw new ApiException(ApiException.ErrorType.CONNECTION_FAILED,
                    "Не удалось подключиться к серверу", e);
        } catch (IOException e) {
            throw new ApiException(ApiException.ErrorType.CONNECTION_FAILED,
                    "Ошибка соединения: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(ApiException.ErrorType.UNKNOWN,
                    "Запрос был прерван", e);
        }
    }

    private void checkHttpStatus(HttpResponse<?> response) throws ApiException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }

        String body = response.body() != null ? response.body().toString() : "";

        switch (status) {
            case 404:
                throw new ApiException(ApiException.ErrorType.NOT_FOUND,
                        "Ресурс не найден: " + body, status);
            case 409:
                throw new ApiException(ApiException.ErrorType.CONFLICT,
                        "Конфликт: " + body, status);
            case 422:
                throw new ApiException(ApiException.ErrorType.UNPROCESSABLE,
                        "Невозможно обработать: " + body, status);
            case 500:
                throw new ApiException(ApiException.ErrorType.HTTP_ERROR,
                        "Внутренняя ошибка сервера: " + body, status);
            default:
                throw new ApiException(ApiException.ErrorType.HTTP_ERROR,
                        "HTTP " + status + ": " + body, status);
        }
    }

    private <T> T parseJson(String json, Class<T> clazz) throws ApiException {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new ApiException(ApiException.ErrorType.INVALID_RESPONSE,
                    "Некорректный JSON от сервера: " + e.getMessage(), e);
        }
    }

    private <T> List<T> parseJsonList(String json) throws ApiException {
        try {
            return objectMapper.readValue(json, new TypeReference<List<T>>() {});
        } catch (JsonProcessingException e) {
            throw new ApiException(ApiException.ErrorType.INVALID_RESPONSE,
                    "Некорректный JSON от сервера: " + e.getMessage(), e);
        }
    }

    private String toJson(Object obj) throws ApiException {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new ApiException(ApiException.ErrorType.INVALID_RESPONSE,
                    "Ошибка сериализации в JSON: " + e.getMessage(), e);
        }
    }
}