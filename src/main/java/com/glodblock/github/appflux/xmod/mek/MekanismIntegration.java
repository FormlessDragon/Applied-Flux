package com.glodblock.github.appflux.xmod.mek;

import ae2.api.parts.IPartHost;
import com.glodblock.github.appflux.AppFlux;
import com.glodblock.github.appflux.api.EnergyPort;
import com.glodblock.github.appflux.common.caps.NetworkFEPower;
import com.glodblock.github.appflux.common.tileentities.TileFluxAccessor;
import com.glodblock.github.appflux.util.AFUtil;
import mekanism.api.energy.IStrictEnergyAcceptor;
import mekanism.api.energy.IStrictEnergyOutputter;
import mekanism.api.energy.IStrictEnergyStorage;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.config.MekanismConfig;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

public final class MekanismIntegration {

    private MekanismIntegration() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(MekanismIntegration.class);
    }

    @Nullable
    public static EnergyPort findPort(TileEntity tile, EnumFacing side, @Nullable EnergyPort fallback) {
        var acceptor = AFUtil.findCapability(tile, side, Capabilities.ENERGY_ACCEPTOR_CAPABILITY);
        var outputter = AFUtil.findCapability(tile, side, Capabilities.ENERGY_OUTPUTTER_CAPABILITY);
        if (acceptor == null && outputter == null) {
            return fallback;
        }
        Rates rates = Rates.current();
        if (rates == null) {
            return fallback;
        }
        var storage = AFUtil.findCapability(tile, side, Capabilities.ENERGY_STORAGE_CAPABILITY);
        return new Port(side, acceptor, outputter, storage, fallback, rates);
    }

    // AE2 registers part capabilities during pre-init, potentially before Mekanism registers its capabilities.
    @SubscribeEvent
    public static void attachCapabilities(AttachCapabilitiesEvent<TileEntity> event) {
        TileEntity tile = event.getObject();
        if (tile instanceof TileFluxAccessor || tile instanceof IPartHost) {
            event.addCapability(AppFlux.id("mekanism_energy"), new Provider(tile));
        }
    }

    record Rates(double joulesPerFE, double fePerJoule) {
        @Nullable
        static Rates current() {
            var config = MekanismConfig.current().general;
            double from = config.FROM_FORGE.val();
            double to = config.TO_FORGE.val();
            if (config.blacklistForge.val() || !Double.isFinite(from) || !Double.isFinite(to) || from <= 0 || to <= 0) {
                return null;
            }
            return new Rates(from, to);
        }
    }

    record Port(EnumFacing side, @Nullable IStrictEnergyAcceptor acceptor, @Nullable IStrictEnergyOutputter outputter,
                @Nullable IStrictEnergyStorage storage, @Nullable EnergyPort fallback, Rates rates) implements EnergyPort {
        @Override
        public long receive(long amount, boolean simulate) {
            if (acceptor == null) {
                return fallback == null ? 0 : fallback.receive(amount, simulate);
            }
            if (amount <= 0 || !acceptor.canReceiveEnergy(side)) {
                return 0;
            }
            double offered = amount * rates.joulesPerFE;
            double accepted = acceptor.acceptEnergy(side, offered, simulate);
            if (accepted >= offered) {
                return amount;
            }
            // Offer whole FE in simulation and pay for any partial FE actually consumed.
            double fe = accepted / rates.joulesPerFE;
            return Math.clamp((long) (simulate ? fe : Math.ceil(fe)), 0L, amount);
        }

        @Override
        public long extract(long amount, boolean simulate) {
            if (outputter == null) {
                return fallback == null ? 0 : fallback.extract(amount, simulate);
            }
            if (amount <= 0 || !outputter.canOutputEnergy(side)) {
                return 0;
            }
            double requested = amount / rates.fePerJoule;
            double extracted = outputter.pullEnergy(side, requested, simulate);
            return extracted >= requested ? amount : Math.clamp((long) (extracted * rates.fePerJoule), 0L, amount);
        }

        @Override
        public long stored() {
            if (storage == null) {
                return fallback == null ? 0 : fallback.stored();
            }
            return Math.max(0, (long) (storage.getEnergy() * rates.fePerJoule));
        }
    }

    private record Provider(TileEntity tile) implements ICapabilityProvider {
        @Override
        public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
            return getCapability(capability, side) != null;
        }

        @Override
        public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
            if (capability != Capabilities.ENERGY_ACCEPTOR_CAPABILITY
                    && capability != Capabilities.ENERGY_OUTPUTTER_CAPABILITY) {
                return null;
            }
            NetworkFEPower power = NetworkFEPower.find(tile, side);
            if (power == null) {
                return null;
            }
            Rates rates = Rates.current();
            if (rates == null) {
                return null;
            }
            var accessor = new Accessor(power, rates);
            return capability == Capabilities.ENERGY_ACCEPTOR_CAPABILITY
                    ? Capabilities.ENERGY_ACCEPTOR_CAPABILITY.cast(accessor)
                    : Capabilities.ENERGY_OUTPUTTER_CAPABILITY.cast(accessor);
        }
    }

    record Accessor(EnergyPort power, Rates rates) implements IStrictEnergyAcceptor, IStrictEnergyOutputter {
        @Override
        public boolean canReceiveEnergy(EnumFacing side) {
            return true;
        }

        @Override
        public boolean canOutputEnergy(EnumFacing side) {
            return true;
        }

        @Override
        public double acceptEnergy(EnumFacing side, double joules, boolean simulate) {
            if (!(joules > 0)) {
                return 0;
            }
            long fe = (long) (joules * rates.fePerJoule);
            // Mekanism probes with 1 J, which is less than one FE at the default ratio.
            if (simulate && fe == 0) {
                return power.receive(1, true) > 0 ? joules : 0;
            }
            return Math.min(joules, power.receive(fe, simulate) / rates.fePerJoule);
        }

        @Override
        public double pullEnergy(EnumFacing side, double joules, boolean simulate) {
            if (!(joules > 0)) {
                return 0;
            }
            long fe = (long) (joules / rates.joulesPerFE);
            return Math.min(joules, power.extract(fe, simulate) * rates.joulesPerFE);
        }
    }
}
