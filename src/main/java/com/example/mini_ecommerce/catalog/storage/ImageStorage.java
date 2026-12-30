package com.example.mini_ecommerce.catalog.storage;

public interface ImageStorage {

    void save(String storageKey, byte[] content);

    void delete(String storageKey);
}
