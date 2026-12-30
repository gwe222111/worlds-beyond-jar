package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import javax.annotation.Nullable;

/** A thin, portable sleeping surface made by spreading a Capes & Cloaks item on the ground. */
public final class CloakBedrollBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D);

    public CloakBedrollBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, @Nullable Entity player) {
        return true;
    }

    @Override
    public Direction getBedDirection(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CloakBedrollBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof CloakBedrollBlockEntity bedroll)) {
            return InteractionResult.CONSUME;
        }

        if (player.isShiftKeyDown()) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (bedroll.isOccupied()) {
                player.displayClientMessage(Component.literal(
                    "Нельзя свернуть плащ, пока на нём спит игрок."), true);
                return InteractionResult.CONSUME;
            }
            ItemStack cloak = bedroll.takeCloak();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            if (!cloak.isEmpty()) {
                if (!player.getInventory().add(cloak)) player.drop(cloak, false);
                player.displayClientMessage(Component.literal("Ты свернул плащ и забрал его."), true);
            }
            return InteractionResult.CONSUME;
        }

        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack cloak = bedroll.getCloak();
        if (bedroll.isOccupied()) {
            player.displayClientMessage(Component.literal("На этой подстилке уже кто-то отдыхает."), true);
            return InteractionResult.CONSUME;
        }
        if (cloak.isEmpty() || !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(cloak)) {
            player.displayClientMessage(Component.literal("Подстилка повреждена: плащ внутри не найден."), true);
            return InteractionResult.CONSUME;
        }
        if (!CloakDurabilityService.isUsable(cloak)) {
            player.displayClientMessage(Component.literal("Плащ полностью изношен. Забери его и почини."), true);
            return InteractionResult.CONSUME;
        }

        // The Forge bed hook recognizes this block through isBed() and still runs Sleep Rework checks.
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.startSleepInBed(pos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos,
                         BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof CloakBedrollBlockEntity bedroll) {
                ItemStack cloak = bedroll.takeCloak();
                if (!cloak.isEmpty()) Block.popResource(level, pos, cloak);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void setBedOccupied(BlockState state, Level level, BlockPos pos,
                               LivingEntity sleeper, boolean occupied) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof CloakBedrollBlockEntity bedroll) {
            bedroll.setOccupied(occupied);
        }
    }

    @Override
    public Optional<Vec3> getRespawnPosition(BlockState state, EntityType<?> type,
                                             LevelReader level, BlockPos pos,
                                             float orientation, @Nullable LivingEntity entity) {
        // A portable bedroll is a place to rest, never a permanent respawn anchor.
        return Optional.empty();
    }
}
