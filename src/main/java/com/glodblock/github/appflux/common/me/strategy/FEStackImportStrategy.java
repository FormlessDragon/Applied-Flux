package com.glodblock.github.appflux.common.me.strategy;

import ae2.api.behaviors.StackImportStrategy;
import ae2.api.behaviors.StackTransferContext;
import ae2.api.config.Actionable;
import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

public class FEStackImportStrategy implements StackImportStrategy {

    private final EnergyPort storage;

    public FEStackImportStrategy(WorldServer level, BlockPos fromPos, EnumFacing fromSide) {
        this.storage = EnergyPort.find(level.getTileEntity(fromPos), fromSide);
    }

    @Override
    public boolean transfer(StackTransferContext context) {
        if (storage == null || !context.isKeyTypeEnabled(FluxKey.of(EnergyType.FE).getType())) {
            return false;
        }
        FluxKey key = FluxKey.of(EnergyType.FE);
        if (!context.isInFilter(key)) {
            return false;
        }
        long perOperation = key.getAmountPerOperation();
        long simulated = storage.extract(perOperation * context.getOperationsRemaining(), true);
        if (simulated <= 0) {
            return false;
        }
        var inventory = context.getInternalStorage().getInventory();
        long space = inventory.insert(key, simulated, Actionable.SIMULATE, context.getActionSource());
        if (space <= 0) {
            return false;
        }
        long extracted = storage.extract(space, false);
        long inserted = inventory.insert(key, extracted, Actionable.MODULATE, context.getActionSource());
        if (inserted < extracted) {
            storage.receive(extracted - inserted, false);
        }
        context.reduceOperationsRemaining(Math.ceilDiv(inserted, perOperation));
        return inserted > 0;
    }
}
