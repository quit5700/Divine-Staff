package cn.quit5700.divinestaff;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import com.mojang.serialization.DynamicOps;
/** The saved NBT layout is unchanged; only dynamic registry resolution is supplied. */
public final class StaffRegistryContext {
 private static volatile HolderLookup.Provider lookup;
 public static void initialize(){
  ServerLifecycleEvents.SERVER_STARTED.register(server->lookup=server.registryAccess());
  ServerLifecycleEvents.SERVER_STOPPED.register(server->lookup=null);
 }
 public static DynamicOps<Tag> ops(){
  HolderLookup.Provider current=lookup;
  if(current==null)current=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
  return RegistryOps.create(NbtOps.INSTANCE,current);
 }
 private StaffRegistryContext(){}
}
