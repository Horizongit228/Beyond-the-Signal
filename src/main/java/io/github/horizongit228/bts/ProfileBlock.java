package io.github.horizongit228.bts;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
public final class ProfileBlock extends Block {
    public static final VoxelShape SOLAR=createCuboidShape(0,0,0,16,5,16);
    public static final VoxelShape CABLE=VoxelShapes.union(createCuboidShape(5,5,5,11,11,11),
        createCuboidShape(0,6,6,16,10,10),createCuboidShape(6,0,6,10,16,10),createCuboidShape(6,6,0,10,10,16));
    private final VoxelShape shape;
    public ProfileBlock(Settings settings,VoxelShape shape){super(settings);this.shape=shape;}
    @Override protected VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx){return shape;}
    @Override protected VoxelShape getCollisionShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx){return shape;}
}
