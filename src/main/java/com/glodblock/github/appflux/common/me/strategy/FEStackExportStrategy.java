package com.glodblock.github.appflux.common.me.strategy;

import ae2.api.behaviors.StackExportStrategy;
import ae2.api.behaviors.StackTransferContext;
import ae2.api.config.Actionable;
import ae2.api.stacks.AEKey;
import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.common.me.energy.EnergyHandler;
import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

public class FEStackExportStrategy implements StackExportStrategy {

    private final EnergyPort storage;

    public FEStackExportStrategy(WorldServer level, BlockPos fromPos, EnumFacing fromSide) {
        this.storage = EnergyPort.find(level.getTileEntity(fromPos), fromSide);
    }

    @Override
    public long transfer(StackTransferContext context, AEKey what, long amount) {
        if (storage == null || !FluxKey.of(EnergyType.FE).equals(what)) {
            return 0;
        }
        return EnergyHandler.send(storage, amount, context.getInternalStorage().getInventory(), context.getActionSource());
    }

    @Override
    public long push(AEKey what, long amount, Actionable mode) {
        if (storage == null || !FluxKey.of(EnergyType.FE).equals(what)) {
            return 0;
        }
        return storage.receive(amount, mode.isSimulate());
    }
}
