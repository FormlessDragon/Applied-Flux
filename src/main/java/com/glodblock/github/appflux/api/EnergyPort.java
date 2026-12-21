package com.glodblock.github.appflux.api;

import com.glodblock.github.appflux.util.AFUtil;
import com.glodblock.github.appflux.xmod.fluxnetworks.FluxNetworksIntegration;
import com.glodblock.github.appflux.xmod.forge.ForgeEnergyPort;
import com.glodblock.github.appflux.xmod.mek.MekanismIntegration;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;

/** A sided energy connection. All amounts are in whole FE. */
public interface EnergyPort {
    long receive(long amount, boolean simulate);

    long extract(long amount, boolean simulate);

    long stored();

    @Nullable
    static EnergyPort find(TileEntity tile, EnumFacing side) {
        if (tile == null) {
            return null;
        }
        if (Loader.isModLoaded("fluxnetworks")) {
            EnergyPort plug = FluxNetworksIntegration.findPlug(tile, side);
            if (plug != null) {
                return plug;
            }
        }
        IEnergyStorage fe = AFUtil.findCapability(tile, side, CapabilityEnergy.ENERGY);
        if (fe instanceof EnergyPort port) {
            return port;
        }
        EnergyPort fallback = fe == null ? null : new ForgeEnergyPort(fe);
        return Loader.isModLoaded("mekanism") ? MekanismIntegration.findPort(tile, side, fallback) : fallback;
    }
}
