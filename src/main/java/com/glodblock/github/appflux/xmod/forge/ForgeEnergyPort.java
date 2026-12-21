package com.glodblock.github.appflux.xmod.forge;

import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.util.AFUtil;
import net.minecraftforge.energy.IEnergyStorage;

public record ForgeEnergyPort(IEnergyStorage storage) implements EnergyPort {
    @Override
    public long receive(long amount, boolean simulate) {
        return amount <= 0 ? 0 : storage.receiveEnergy(AFUtil.clampLong(amount), simulate);
    }

    @Override
    public long extract(long amount, boolean simulate) {
        return amount <= 0 ? 0 : storage.extractEnergy(AFUtil.clampLong(amount), simulate);
    }

    @Override
    public long stored() {
        return storage.getEnergyStored();
    }
}
