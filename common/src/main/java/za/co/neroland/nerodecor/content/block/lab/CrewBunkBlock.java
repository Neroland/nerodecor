package za.co.neroland.nerodecor.content.block.lab;

import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.furniture.DecorBedBlock;
import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/**
 * Crew bunk: a bed with a privacy hood at its head ({@code facing} foot -> head, {@code part} head / foot). Since 0.18.0
 * it is slept in like any bed; before that it was for show. Its loot table drops only from {@code part=head}.
 */
public class CrewBunkBlock extends DecorBedBlock {

    private static final VoxelShape HEAD_NORTH = ModelShapes.or(
            ModelShapes.box(0, 0, 0, 16, 15, 2),
            ModelShapes.box(0, 0, 2, 16, 9, 16),
            ModelShapes.box(0, 9, 2, 16, 15, 8));
    private static final VoxelShape FOOT_NORTH = ModelShapes.or(
            ModelShapes.box(0, 0, 0, 16, 9, 14),
            ModelShapes.box(0, 0, 14, 16, 10, 16));

    public CrewBunkBlock(Properties properties) {
        super(properties, HEAD_NORTH, FOOT_NORTH);
    }
}
