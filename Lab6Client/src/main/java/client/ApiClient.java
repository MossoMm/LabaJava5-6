package client;

import dto.PartyDto;
import dto.SnapshotDto;

import java.io.IOException;
import java.util.List;
import java.util.Optional;


public interface ApiClient {
    List<PartyDto> findAll() throws ApiException;
    Optional<PartyDto> findByKey(String article) throws ApiException;
    PartyDto create(PartyDto dto) throws ApiException;
    PartyDto update(String article, PartyDto dto) throws ApiException;
    void delete(String article) throws ApiException;
    List<PartyDto> getRange(String from, String to) throws ApiException;
    byte[] export(String format) throws ApiException;
    void importData(String format, byte[] data) throws ApiException;
    SnapshotDto getSnapshot() throws ApiException;
}