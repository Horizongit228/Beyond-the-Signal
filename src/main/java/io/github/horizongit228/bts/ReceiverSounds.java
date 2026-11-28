package io.github.horizongit228.bts;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ReceiverSounds {
    public static final SoundEvent TUNE = register("receiver.tune");
    public static final SoundEvent NOISE = register("receiver.noise");
    public static final SoundEvent DETECT = register("receiver.detect");
    public static final SoundEvent INTERFERENCE = register("receiver.interference");
    private ReceiverSounds() {}
    private static SoundEvent register(String name) {
        var id = Identifier.of(BeyondTheSignal.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }
    public static void init() {}
    public static void play(World world, BlockPos pos, SoundEvent event, float volume) {
        world.playSound(null, pos, event, SoundCategory.BLOCKS, volume, 1.0f);
    }
}
