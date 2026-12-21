package com.glodblock.github.appflux.api;

import ae2.api.networking.IGridNodeService;
import com.glodblock.github.appflux.common.me.service.EnergyDistributeService;

public interface IEnergyDistributor extends IGridNodeService {
    void distribute();

    boolean isActive();

    void setServiceHost(EnergyDistributeService service);
}
