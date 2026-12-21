package com.glodblock.github.appflux.xmod.fluxnetworks;

import ae2.api.parts.IPartHost;
import ae2.api.upgrades.IUpgradeableObject;
import ae2.helpers.InterfaceLogicHost;
import ae2.helpers.patternprovider.PatternProviderLogicHost;
import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.common.AFItemAndBlock;
import com.glodblock.github.appflux.common.caps.NetworkFEPower;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import sonar.fluxnetworks.api.energy.ITileEnergyHandler;
import sonar.fluxnetworks.api.tiles.IFluxConnector;
import sonar.fluxnetworks.common.handler.TileEntityHandler;

import javax.annotation.Nullable;

public final class FluxNetworksIntegration implements ITileEnergyHandler {

    public static void register() {
        // Flux Networks uses the first matching handler. Its Forge handler narrows transfers to int.
        TileEntityHandler.tileEnergyHandlers.addFirst(new FluxNetworksIntegration());
    }

    @Nullable
    public static EnergyPort findPlug(TileEntity tile, EnumFacing side) {
        if (side != null && tile instanceof IFluxConnector connector && connector.getConnectionType().isPlug()) {
            return new Plug(connector, side);
        }
        return null;
    }

    record Plug(IFluxConnector connector, EnumFacing side) implements EnergyPort {
        @Override
        public long receive(long amount, boolean simulate) {
            if (amount <= 0 || !connector.isActive()) {
                return 0;
            }
            return connector.getTransferHandler().receiveFromSupplier(amount, side, simulate);
        }

        @Override
        public long extract(long amount, boolean simulate) {
            return 0;
        }

        @Override
        public long stored() {
            return connector.getTransferBuffer();
        }
    }

    @Override
    public boolean hasCapability(TileEntity tile, EnumFacing side) {
        if (tile == null || tile.isInvalid() || side == null) {
            return false;
        }
        if (NetworkFEPower.find(tile, side) != null) {
            return true;
        }
        // Plugs only accept pushes from recognized neighbors, including induction card hosts.
        Object host = tile instanceof IPartHost parts ? parts.getPart(side) : tile;
        return (host instanceof InterfaceLogicHost || host instanceof PatternProviderLogicHost)
                && ((IUpgradeableObject) host).isUpgradedWith(AFItemAndBlock.INDUCTION_CARD);
    }

    @Override
    public boolean canAddEnergy(TileEntity tile, EnumFacing side) {
        return NetworkFEPower.find(tile, side) != null;
    }

    @Override
    public boolean canRemoveEnergy(TileEntity tile, EnumFacing side) {
        return NetworkFEPower.find(tile, side) != null;
    }

    @Override
    public long addEnergy(long amount, TileEntity tile, EnumFacing side, boolean simulate) {
        NetworkFEPower power = NetworkFEPower.find(tile, side);
        return power == null ? 0 : power.receive(amount, simulate);
    }

    @Override
    public long removeEnergy(long amount, TileEntity tile, EnumFacing side) {
        NetworkFEPower power = NetworkFEPower.find(tile, side);
        return power == null ? 0 : power.extract(amount, false);
    }
}
