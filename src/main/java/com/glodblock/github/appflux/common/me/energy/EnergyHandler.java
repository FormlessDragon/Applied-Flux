package com.glodblock.github.appflux.common.me.energy;

import ae2.api.config.Actionable;
import ae2.api.config.PowerUnit;
import ae2.api.networking.energy.IEnergyService;
import ae2.api.networking.security.IActionSource;
import ae2.api.networking.storage.IStorageService;
import ae2.api.storage.MEStorage;
import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.api.SendAction;
import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;
import com.glodblock.github.appflux.util.AFConfig;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

public final class EnergyHandler {

    private EnergyHandler() {
    }

    public static SendAction getHandler(TileEntity te, EnumFacing side) {
        EnergyPort target = EnergyPort.find(te, side);
        return target == null ? SendAction.NOOP
                : (storage, source) -> send(target, AFConfig.getFluxAccessorIO(), storage.getInventory(), source);
    }

    public static long send(EnergyPort target, long amount, MEStorage inventory, IActionSource source) {
        if (amount <= 0) {
            return 0;
        }
        long toAdd = Math.min(amount, target.receive(amount, true));
        if (toAdd <= 0) {
            return 0;
        }
        FluxKey key = FluxKey.of(EnergyType.FE);
        long drained = inventory.extract(key, toAdd, Actionable.MODULATE, source);
        if (drained <= 0) {
            return 0;
        }
        long accepted = Math.clamp(target.receive(drained, false), 0L, drained);
        if (accepted < drained) {
            inventory.insert(key, drained - accepted, Actionable.MODULATE, source);
        }
        return accepted;
    }

    public static void chargeNetwork(IEnergyService energy, IStorageService storage, IActionSource source) {
        double demandAE = Math.max(0, energy.getEnergyDemand(Integer.MAX_VALUE));
        long demandFE = (long) PowerUnit.AE.convertTo(PowerUnit.FE, demandAE);
        long toDrain = Math.min(demandFE, AFConfig.getFluxAccessorIO());
        long drained = storage.getInventory().extract(FluxKey.of(EnergyType.FE), toDrain, Actionable.MODULATE, source);
        if (drained > 0) {
            energy.injectPower(PowerUnit.FE.convertTo(PowerUnit.AE, drained), Actionable.MODULATE);
        }
    }

}
