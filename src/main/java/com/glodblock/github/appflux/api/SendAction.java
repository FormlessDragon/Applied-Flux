package com.glodblock.github.appflux.api;

import ae2.api.networking.security.IActionSource;
import ae2.api.networking.storage.IStorageService;

public interface SendAction {
    SendAction NOOP = (storage, source) -> {
    };

    void send(IStorageService storage, IActionSource source);
}
