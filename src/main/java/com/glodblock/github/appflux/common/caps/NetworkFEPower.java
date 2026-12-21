package com.glodblock.github.appflux.common.caps;

import ae2.api.config.Actionable;
import ae2.api.networking.security.IActionSource;
import ae2.api.networking.storage.IStorageService;
import ae2.api.parts.IPartHost;
import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;
import com.glodblock.github.appflux.common.tileentities.TileFluxAccessor;
import com.glodblock.github.appflux.util.AFConfig;
import com.glodblock.github.appflux.util.AFUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class NetworkFEPower implements IEnergyStorage, EnergyPort {

    private final Supplier<IStorageService> storageSupplier;
    private final IActionSource source;

    public NetworkFEPower(Supplier<IStorageService> storageSupplier, IActionSource source) {
        this.storageSupplier = storageSupplier;
        this.source = source;
    }

    @Nullable
    public static NetworkFEPower find(TileEntity tile, EnumFacing side) {
        if ((tile instanceof TileFluxAccessor || tile instanceof IPartHost) && !tile.isInvalid()
                && tile.getCapability(CapabilityEnergy.ENERGY, side) instanceof NetworkFEPower power) {
            return power;
        }
        return null;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return AFUtil.clampLong(receive(maxReceive, simulate));
    }

    @Override
    public long receive(long maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        IStorageService storage = storageSupplier.get();
        if (storage == null) {
            return 0;
        }
        return storage.getInventory().insert(
                FluxKey.of(EnergyType.FE),
                Math.min(maxReceive, AFConfig.getFluxAccessorIO()),
                Actionable.ofSimulate(simulate),
                source
        );
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return AFUtil.clampLong(extract(maxExtract, simulate));
    }

    @Override
    public long extract(long maxExtract, boolean simulate) {
        if (maxExtract <= 0) {
            return 0;
        }
        IStorageService storage = storageSupplier.get();
        if (storage == null) {
            return 0;
        }
        return storage.getInventory().extract(
                FluxKey.of(EnergyType.FE),
                Math.min(maxExtract, AFConfig.getFluxAccessorIO()),
                Actionable.ofSimulate(simulate),
                source
        );
    }

    @Override
    public int getEnergyStored() {
        return AFUtil.clampLong(stored());
    }

    @Override
    public long stored() {
        IStorageService storage = storageSupplier.get();
        return storage == null ? 0 : storage.getCachedInventory().get(FluxKey.of(EnergyType.FE));
    }

    @Override
    public int getMaxEnergyStored() {
        IStorageService storage = storageSupplier.get();
        if (storage == null) {
            return 0;
        }
        long accepted = storage.getInventory().insert(
                FluxKey.of(EnergyType.FE),
                Long.MAX_VALUE - 1,
                Actionable.SIMULATE,
                source
        );
        return AFUtil.clampLong(accepted);
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
