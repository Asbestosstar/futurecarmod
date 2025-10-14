// ChargerBlock.java
package com.asbestosstar.futurecar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

public class ChargerBlock extends Block {
    public ChargerBlock() {
        super(Properties.of().mapColor(MapColor.METAL).strength(2.0f));
    }

    // Optional: Make it look like a machine
    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }
}